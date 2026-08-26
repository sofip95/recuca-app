-- ============================================================================
-- V10 · Vistas de lo derivable (MER §21.1, criterio C11)
-- Recuca — SG de SST y RRHH · esquema físico v2.0 · PostgreSQL 18 (DEC-041)
-- Migración generada desde el esquema verificado; NO editar una migración ya
-- aplicada: los cambios van en una migración nueva (Flyway calcula la suma de
-- verificación de cada archivo y falla si un archivo aplicado cambia).
-- ============================================================================

-- ============================================================================
-- Vistas de lo derivable (MER §21.1, criterio C11)
-- El esquema reportes NO contiene tablas: los reportes se generan bajo demanda.
-- ============================================================================

CREATE VIEW reportes.v_ficha_empleado AS
SELECT e.id AS empleado_id, e.identidad_numero, e.nombres, e.apellidos, e.estado,
       c.id AS cargo_id, c.nombre AS cargo, c.area_dependencia,
       date_part('year', age(e.fecha_nacimiento))::smallint AS edad,
       pl.id AS periodo_laboral_id, pl.fecha_inicio AS fecha_ingreso,
       ct.tipo AS tipo_contrato_vigente
FROM empleados.empleado e
JOIN empleados.cargo c ON c.id = e.cargo_id
LEFT JOIN empleados.periodo_laboral pl ON pl.empleado_id = e.id AND pl.estado = 'VIGENTE'
LEFT JOIN contratos.contrato ct ON ct.periodo_laboral_id = pl.id AND ct.estado = 'VIGENTE';
COMMENT ON VIEW reportes.v_ficha_empleado IS 'Los cuatro datos derivados de la ficha resueltos en un solo lugar: área desde el cargo, fecha de ingreso desde el periodo vigente, tipo de contrato desde el contrato vigente y edad desde la fecha de nacimiento (criterio C11, RN-21, RF-EMP-08). Ninguno tiene columna. El tipo de contrato puede venir nulo: un empleado activo puede no tener contrato vigente (CU-038 FA-02).';

CREATE VIEW reportes.v_vencimiento AS
SELECT 'DOCUMENTO'::varchar(25) AS entidad_tipo, d.id AS entidad_id, d.empleado_id,
       d.nombre AS descripcion, d.fecha_vencimiento,
       (d.fecha_vencimiento - CURRENT_DATE) AS dias_restantes,
       (d.fecha_vencimiento < CURRENT_DATE) AS vencido
FROM documental.documento_empleado d
JOIN empleados.empleado e ON e.id = d.empleado_id AND e.estado = 'ACTIVO'
WHERE d.tiene_vencimiento AND d.estado = 'VIGENTE'
UNION ALL
SELECT 'CONTRATO', ct.id, ct.empleado_id, ct.tipo, ct.fecha_terminacion,
       (ct.fecha_terminacion - CURRENT_DATE), (ct.fecha_terminacion < CURRENT_DATE)
FROM contratos.contrato ct
JOIN empleados.empleado e ON e.id = ct.empleado_id AND e.estado = 'ACTIVO'
WHERE ct.estado = 'VIGENTE' AND ct.tiene_vencimiento
UNION ALL
SELECT 'EVALUACION_MEDICA', em.id, em.empleado_id, em.tipo, em.proxima_evaluacion_fecha,
       (em.proxima_evaluacion_fecha - CURRENT_DATE), (em.proxima_evaluacion_fecha < CURRENT_DATE)
FROM sst.evaluacion_medica em
JOIN empleados.empleado e ON e.id = em.empleado_id AND e.estado = 'ACTIVO'
WHERE em.proxima_evaluacion_fecha IS NOT NULL;
COMMENT ON VIEW reportes.v_vencimiento IS 'Reporte consolidado de vencimientos (RF-REP-02, CU-115). La condición de vencido se calcula aquí y no se almacena (DEC-031). Solo empleados activos: los vencimientos de un retirado no requieren gestión (RN-04, RN-11).';

CREATE VIEW reportes.v_calendario_empleado AS
SELECT n.empleado_id, d::date AS fecha, 'NOVEDAD'::varchar(12) AS clase,
       n.tipo::varchar(40) AS detalle, n.id AS origen_id
FROM novedades.novedad_ausentismo n
CROSS JOIN LATERAL generate_series(n.fecha_inicio, n.fecha_fin, interval '1 day') AS d
WHERE n.estado = 'APROBADA'
UNION ALL
SELECT m.empleado_id, m.fecha_local, 'MARCACION', m.origen::varchar(40), m.id
FROM asistencia.marcacion m;
COMMENT ON VIEW reportes.v_calendario_empleado IS 'Calendario descriptivo por día (RF-TIE-01, CU-051). PROYECCIÓN, no entidad (DEC-033): almacenarlo crearía dos fuentes de verdad que divergirían al cancelarse una novedad. Es descriptivo: no compara contra ninguna meta ni determina cumplimiento (RN-17).';

CREATE VIEW reportes.v_horas_trabajadas_dia AS
WITH par AS (
    SELECT m.empleado_id, m.fecha_local, m.ocurrida_en AS entrada, m.tipo,
           LEAD(m.ocurrida_en) OVER (PARTITION BY m.empleado_id, m.fecha_local ORDER BY m.ocurrida_en) AS salida,
           LEAD(m.tipo)        OVER (PARTITION BY m.empleado_id, m.fecha_local ORDER BY m.ocurrida_en) AS tipo_siguiente
    FROM asistencia.marcacion m)
SELECT empleado_id, fecha_local,
       (SUM(EXTRACT(EPOCH FROM (salida - entrada)) / 3600.0)
          FILTER (WHERE tipo = 'ENTRADA' AND tipo_siguiente = 'SALIDA'))::numeric(6,2) AS horas_trabajadas,
       bool_or(tipo = 'ENTRADA' AND (salida IS NULL OR tipo_siguiente <> 'SALIDA')) AS registro_incompleto
FROM par GROUP BY empleado_id, fecha_local;
COMMENT ON VIEW reportes.v_horas_trabajadas_dia IS 'Horas entre marcaciones emparejadas (RF-ASI-02, CU-059). Aritmética sobre el propio registro: no se compara contra jornada alguna ni genera alerta (RN-17, RN-18). Un día con entrada sin salida se señala como incompleto: el sistema NUNCA infiere una marcación faltante, porque suponerla produciría un dato inventado indistinguible de uno real (CU-059 FE-01).';

CREATE VIEW reportes.v_consolidado_mensual AS
SELECT e.id AS empleado_id, date_trunc('month', c.fecha)::date AS mes,
       COUNT(DISTINCT c.fecha) FILTER (WHERE c.clase = 'MARCACION') AS dias_con_marcacion,
       COUNT(DISTINCT c.fecha) FILTER (WHERE c.clase = 'NOVEDAD')   AS dias_cubiertos_por_novedades
FROM empleados.empleado e
LEFT JOIN reportes.v_calendario_empleado c ON c.empleado_id = e.id
WHERE e.estado = 'ACTIVO'
GROUP BY e.id, date_trunc('month', c.fecha);
COMMENT ON VIEW reportes.v_consolidado_mensual IS 'Consolidado general con las tres columnas de RF-TIE-03 y ninguna más (CU-053). NO incluye meta del mes ni saldo final: esos conceptos fueron retirados del alcance (RN-17, DEC-010) y una vista no puede almacenarlos por descuido.';

