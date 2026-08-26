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

-- ============================================================================
-- CARGA INICIAL
-- ============================================================================
-- NOTA SOBRE EL ALCANCE DE LA CARGA INICIAL
-- Se precargan unicamente los dominios de valores que el Anexo D del Analisis
-- de Requisitos v3.1 fija de antemano (RF-EMP-15), mas los tipos de documento
-- del Anexo B, los hitos de anticipacion de RF-NOT-02 y las matrices maestras
-- de RF-SST-01. Quedan DELIBERADAMENTE VACIOS:
--   * empleados.cargo            -> son propios de Recuca, no los define ningun
--                                   anexo; los crea el administrador (RF-EMP-11).
--   * catalogo TURNO             -> igual razon (RF-EMP-13). El turno es un dato
--                                   descriptivo, no una jornada (RN-17).
-- Consecuencia operativa: antes de crear el primer empleado el administrador
-- debe registrar al menos un cargo y al menos un turno, porque empleado.cargo_id
-- y empleado.turno_elemento_id son NOT NULL. Precargarlos con valores inventados
-- seria peor: introduciria datos que nadie valido y que quedarian en la ficha.
INSERT INTO empleados.catalogo_parametrico (codigo, nombre, es_clasificacion_oficial, fuente_oficial) VALUES
 ('TURNO','Turnos', false, NULL),
 ('GENERO','Género', false, NULL),
 ('ETNIA','Etnia', true, 'DANE — autorreconocimiento étnico'),
 ('DISCAPACIDAD','Discapacidad', true, 'Registro de Localización y Caracterización de Personas con Discapacidad — Ministerio de Salud'),
 ('ESTADO_CIVIL','Estado civil', false, NULL),
 ('TIPO_VIVIENDA','Tipo de vivienda', false, NULL),
 ('MEDIO_TRANSPORTE','Medio de transporte habitual', false, NULL),
 ('NIVEL_SISBEN','Nivel Sisbén', true, 'Sisbén metodología IV'),
 ('NIVEL_ESCOLARIDAD','Nivel de escolaridad', false, NULL),
 ('ESTADO_CAMBIO_SGSST','Estado del cambio del SG-SST', false, NULL);

INSERT INTO empleados.elemento_catalogo (catalogo_parametrico_id, nombre, orden, es_valor_oficial)
SELECT c.id, v.nombre, v.orden, c.es_clasificacion_oficial
FROM empleados.catalogo_parametrico c
JOIN (VALUES
 ('GENERO','Masculino',1),('GENERO','Femenino',2),('GENERO','Otro',3),('GENERO','Prefiere no declararlo',4),
 ('ETNIA','Indígena',1),('ETNIA','Gitano (Rrom)',2),
 ('ETNIA','Raizal del Archipiélago de San Andrés y Providencia',3),
 ('ETNIA','Palenquero de San Basilio',4),
 ('ETNIA','Negro, mulato, afrodescendiente o afrocolombiano',5),
 ('ETNIA','Ninguno de los anteriores',6),
 ('DISCAPACIDAD','Ninguna',1),('DISCAPACIDAD','Física',2),('DISCAPACIDAD','Visual',3),
 ('DISCAPACIDAD','Auditiva',4),('DISCAPACIDAD','Sordoceguera',5),('DISCAPACIDAD','Intelectual',6),
 ('DISCAPACIDAD','Psicosocial',7),('DISCAPACIDAD','Múltiple',8),
 ('ESTADO_CIVIL','Soltero',1),('ESTADO_CIVIL','Casado',2),('ESTADO_CIVIL','Unión libre',3),
 ('ESTADO_CIVIL','Separado',4),('ESTADO_CIVIL','Divorciado',5),('ESTADO_CIVIL','Viudo',6),
 ('TIPO_VIVIENDA','Propia',1),('TIPO_VIVIENDA','Familiar',2),('TIPO_VIVIENDA','Arrendada',3),('TIPO_VIVIENDA','Compartida',4),
 ('MEDIO_TRANSPORTE','A pie',1),('MEDIO_TRANSPORTE','Bicicleta',2),('MEDIO_TRANSPORTE','Motocicleta',3),
 ('MEDIO_TRANSPORTE','Transporte público',4),('MEDIO_TRANSPORTE','Vehículo particular',5),('MEDIO_TRANSPORTE','Transporte de la empresa',6),
 ('NIVEL_SISBEN','No clasificado',1),('NIVEL_SISBEN','Grupo A',2),('NIVEL_SISBEN','Grupo B',3),
 ('NIVEL_SISBEN','Grupo C',4),('NIVEL_SISBEN','Grupo D',5),
 ('NIVEL_ESCOLARIDAD','Ninguno',1),('NIVEL_ESCOLARIDAD','Primaria incompleta',2),('NIVEL_ESCOLARIDAD','Primaria completa',3),
 ('NIVEL_ESCOLARIDAD','Bachillerato incompleto',4),('NIVEL_ESCOLARIDAD','Bachillerato completo',5),
 ('NIVEL_ESCOLARIDAD','Técnico',6),('NIVEL_ESCOLARIDAD','Tecnólogo',7),('NIVEL_ESCOLARIDAD','Universitario',8),
 ('NIVEL_ESCOLARIDAD','Especialización',9),('NIVEL_ESCOLARIDAD','Maestría o doctorado',10),
 ('ESTADO_CAMBIO_SGSST','Identificado',1),('ESTADO_CAMBIO_SGSST','En evaluación',2),
 ('ESTADO_CAMBIO_SGSST','En implementación',3),('ESTADO_CAMBIO_SGSST','Implementado',4),('ESTADO_CAMBIO_SGSST','Cerrado',5)
) AS v(catalogo, nombre, orden) ON v.catalogo = c.codigo;

INSERT INTO documental.tipo_documento (nombre, obligatoriedad, vigencia_referencia) VALUES
 ('Inducción','OBLIGATORIO','No aplica'),
 ('Hoja de vida','OBLIGATORIO','No aplica'),
 ('Afiliación seguridad social','OBLIGATORIO','No aplica'),
 ('ARL','OBLIGATORIO','No aplica'),
 ('Fondo de pensión','OBLIGATORIO','No aplica'),
 ('Cesantías','OPCIONAL','No aplica'),
 ('Caja de compensación','OBLIGATORIO','No aplica'),
 ('Certificado EPS','OBLIGATORIO','No aplica'),
 ('Exámenes ocupacionales','OBLIGATORIO','Cada 2 años'),
 ('Esquema de vacunación','OBLIGATORIO','No aplica'),
 ('Dotación','OPCIONAL','Variable'),
 ('Certificado de trabajo en alturas','CONDICIONADO_AL_CARGO','Cada 18 meses'),
 ('Certificación de manipulación de alimentos','CONDICIONADO_AL_CARGO','Variable'),
 ('Certificación de guía turístico','CONDICIONADO_AL_CARGO','Variable');

INSERT INTO documental.tipo_documento_formato (tipo_documento_id, formato)
SELECT id, 'PDF' FROM documental.tipo_documento;

INSERT INTO notificaciones.configuracion_anticipacion (id) VALUES (1);
INSERT INTO notificaciones.hito_anticipacion (cantidad, unidad) VALUES (1,'MESES'), (15,'DIAS_CALENDARIO'), (8,'DIAS_CALENDARIO');

INSERT INTO matrices.definicion_matriz (codigo, nombre, modulo_dueno) VALUES
 ('MATRIZ_RIESGOS','Matriz de identificación de peligros y valoración de riesgos','sst'),
 ('MATRIZ_EPP','Matriz de elementos de protección personal por cargo','sst'),
 ('MATRIZ_LEGAL','Matriz legal','sst'),
 ('LISTADO_MAESTRO_PHVA','Listado maestro del ciclo PHVA','sst'),
 ('PLANILLAS_PILA','Planillas PILA','seguridad_social'),
 ('CRONOGRAMA_SST','Cronograma de actividades SST','capacitaciones'),
 ('CRONOGRAMA_TALENTO_HUMANO','Cronograma de actividades de Talento Humano','capacitaciones');

INSERT INTO matrices.columna_matriz (definicion_matriz_id, nombre, tipo_dato, obligatoria, orden)
SELECT m.id, v.nombre, v.tipo, v.oblig, v.orden
FROM matrices.definicion_matriz m
JOIN (VALUES
 ('Nivel de riesgo','TEXTO',true,1),('Proceso','TEXTO',true,2),('Actividad','TEXTO',true,3),
 ('Cargo','SELECCION_DE_CARGO',true,4),('Peligro','TEXTO',true,5),('Tipo de peligro','TEXTO',true,6),
 ('Descripción del peligro','TEXTO',false,7),('Intervención realizada','TEXTO',false,8),
 ('Evidencia fotográfica','ARCHIVO',false,9),('Fecha','FECHA',true,10)
) AS v(nombre, tipo, oblig, orden) ON m.codigo = 'LISTADO_MAESTRO_PHVA';

INSERT INTO empleados.campo_empleado (codigo, nombre, grupo_anexo_d, tipo_dato, catalogo_parametrico_id, obligatorio, habilitable_por_solicitud, es_derivado, orden)
SELECT v.codigo, v.nombre, v.grupo, v.tipo,
       (SELECT id FROM empleados.catalogo_parametrico c WHERE c.codigo = v.catalogo),
       v.oblig, v.hab, v.der, v.orden
FROM (VALUES
 ('nombres','Nombres completos','IDENTIDAD','TEXTO',NULL,true,false,false,1),
 ('apellidos','Apellidos','IDENTIDAD','TEXTO',NULL,true,false,false,2),
 ('identidad_tipo','Tipo de documento','IDENTIDAD','ENUMERACION_FIJA',NULL,true,false,false,3),
 ('identidad_numero','Número de documento','IDENTIDAD','TEXTO',NULL,true,false,false,4),
 ('identidad_fecha_expedicion','Fecha de expedición','IDENTIDAD','FECHA',NULL,true,false,false,5),
 ('fecha_nacimiento','Fecha de nacimiento','IDENTIDAD','FECHA',NULL,true,false,false,6),
 ('correo','Correo electrónico','IDENTIDAD','TEXTO',NULL,true,false,false,7),
 ('celular','Celular de contacto','IDENTIDAD','TEXTO',NULL,true,true,false,8),
 ('grupo_sanguineo','Grupo sanguíneo','MEDICA_EMERGENCIA','ENUMERACION_FIJA',NULL,true,false,false,9),
 ('contacto_emergencia_nombre','Contacto de emergencia','MEDICA_EMERGENCIA','TEXTO',NULL,true,true,false,10),
 ('parentesco','Parentesco','MEDICA_EMERGENCIA','TEXTO',NULL,true,true,false,11),
 ('contacto_emergencia_telefono','Teléfono de emergencia','MEDICA_EMERGENCIA','TEXTO',NULL,true,true,false,12),
 ('cargo_id','Cargo','LABORAL','SELECCION_DE_CARGO',NULL,true,false,false,13),
 ('area_dependencia','Área o dependencia','LABORAL','TEXTO',NULL,false,false,true,14),
 ('turno_elemento_id','Turno asignado','LABORAL','SELECCION_DE_CATALOGO','TURNO',true,false,false,15),
 ('salario_base','Salario base','LABORAL','MONEDA',NULL,true,false,false,16),
 ('eps','EPS','LABORAL','TEXTO',NULL,true,true,false,17),
 ('arl','ARL','LABORAL','TEXTO',NULL,true,true,false,18),
 ('fondo_pension','Fondo de pensión','LABORAL','TEXTO',NULL,true,true,false,19),
 ('caja_compensacion','Caja de compensación','LABORAL','TEXTO',NULL,true,true,false,20),
 ('fecha_ingreso','Fecha de ingreso','LABORAL','FECHA',NULL,false,false,true,21),
 ('tipo_contrato','Tipo de contrato','LABORAL','TEXTO',NULL,false,false,true,22),
 ('edad','Edad actual','SOCIAL','ENTERO',NULL,false,false,true,23),
 ('genero_elemento_id','Género','SOCIAL','SELECCION_DE_CATALOGO','GENERO',true,false,false,24),
 ('etnia_elemento_id','Etnia','SOCIAL','SELECCION_DE_CATALOGO','ETNIA',true,false,false,25),
 ('discapacidad_elemento_id','Discapacidad','SOCIAL','SELECCION_DE_CATALOGO','DISCAPACIDAD',true,false,false,26),
 ('estado_civil_elemento_id','Estado civil','SOCIAL','SELECCION_DE_CATALOGO','ESTADO_CIVIL',true,true,false,27),
 ('ciudad_residencia','Lugar de residencia','SOCIAL','TEXTO',NULL,true,true,false,28),
 ('tipo_vivienda_elemento_id','Tipo de vivienda','SOCIAL','SELECCION_DE_CATALOGO','TIPO_VIVIENDA',true,true,false,29),
 ('medio_transporte_elemento_id','Medio de transporte habitual','SOCIAL','SELECCION_DE_CATALOGO','MEDIO_TRANSPORTE',true,true,false,30),
 ('personas_a_cargo','Número de personas a cargo','SOCIAL','ENTERO',NULL,true,true,false,31),
 ('profesion','Profesión','SOCIAL','TEXTO',NULL,false,true,false,32),
 ('ingresos_adicionales','Ingresos mensuales adicionales','SOCIAL','MONEDA',NULL,false,true,false,33),
 ('nivel_sisben_elemento_id','Nivel Sisbén','SOCIAL','SELECCION_DE_CATALOGO','NIVEL_SISBEN',false,true,false,34),
 ('nivel_escolaridad_elemento_id','Nivel de escolaridad','SOCIAL','SELECCION_DE_CATALOGO','NIVEL_ESCOLARIDAD',true,true,false,35),
 ('es_cabeza_de_familia','¿Es cabeza de familia?','SOCIAL','BOOLEANO',NULL,true,true,false,36),
 ('habitos_vida_salud','Hábitos de vida y salud','INFORMACION_DE_VIDA','TEXTO',NULL,false,true,false,37),
 ('desplazamiento_casa_trabajo','Promedio de desplazamiento casa-trabajo','INFORMACION_DE_VIDA','TEXTO',NULL,false,true,false,38),
 ('hobby','Hobby / uso del tiempo libre','INFORMACION_DE_VIDA','TEXTO',NULL,false,true,false,39),
 ('talla_superior','Talla de camisa o superior','TALLAS','TEXTO',NULL,false,true,false,40),
 ('talla_inferior','Talla de pantalón o inferior','TALLAS','TEXTO',NULL,false,true,false,41),
 ('talla_calzado','Talla de calzado','TALLAS','TEXTO',NULL,false,true,false,42)
) AS v(codigo, nombre, grupo, tipo, catalogo, oblig, hab, der, orden);

-- ============================================================================
-- PRIVILEGIOS
-- ============================================================================
DO $roles$
BEGIN
  IF NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname='recuca_app')       THEN CREATE ROLE recuca_app       NOLOGIN; END IF;
  IF NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname='recuca_migracion') THEN CREATE ROLE recuca_migracion NOLOGIN; END IF;
  IF NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname='recuca_lectura')   THEN CREATE ROLE recuca_lectura   NOLOGIN; END IF;
END $roles$;

DO $priv$
DECLARE s text;
BEGIN
  FOREACH s IN ARRAY ARRAY['compartido','seguridad','empleados','documental','contratos','novedades',
                           'asistencia','seguridad_social','notificaciones','biblioteca','matrices',
                           'firma','capacitaciones','sst','reportes']
  LOOP
    EXECUTE format('GRANT USAGE ON SCHEMA %I TO recuca_app, recuca_lectura, recuca_migracion', s);
    -- Solo el rol de migración crea objetos. recuca_app y recuca_lectura no
    -- reciben CREATE en ningún esquema: la aplicación no altera su propia
    -- estructura en caliente (OWASP A05, separación de privilegios). Flyway se
    -- conecta con recuca_migracion y es el único que aplica DDL.
    EXECUTE format('GRANT CREATE ON SCHEMA %I TO recuca_migracion', s);
    EXECUTE format('GRANT SELECT, INSERT, UPDATE ON ALL TABLES IN SCHEMA %I TO recuca_app', s);
    EXECUTE format('GRANT SELECT ON ALL TABLES IN SCHEMA %I TO recuca_lectura', s);
    EXECUTE format('GRANT ALL ON ALL TABLES IN SCHEMA %I TO recuca_migracion', s);
    EXECUTE format('ALTER DEFAULT PRIVILEGES IN SCHEMA %I GRANT SELECT, INSERT, UPDATE ON TABLES TO recuca_app', s);
    EXECUTE format('ALTER DEFAULT PRIVILEGES IN SCHEMA %I GRANT SELECT ON TABLES TO recuca_lectura', s);
  END LOOP;
END $priv$;

-- RN-19 y criterio C6: el rol de aplicación NO recibe DELETE en ningún esquema
-- de negocio. Las dos excepciones documentadas del MER, más la de sesiones, son
-- las únicas que lo requieren y se conceden de forma nominal.
GRANT DELETE ON seguridad.contrasena_anterior            TO recuca_app;
GRANT DELETE ON compartido.aviso_vencimiento_emitido     TO recuca_app;
GRANT DELETE ON seguridad.sesion                         TO recuca_app;

-- RN-07, INV-AUD-01: la bitácora es de solo inserción.
-- OJO: registro_auditoria está particionada. Revocar solo sobre la tabla padre
-- deja el hueco abierto, porque una sentencia dirigida directamente a la
-- partición (UPDATE compartido.registro_auditoria_2026 ...) se valida contra el
-- ACL de la partición, no contra el del padre. Se revoca sobre el padre y sobre
-- todas las particiones existentes.
REVOKE UPDATE ON compartido.registro_auditoria FROM recuca_app;
DO $rev_aud$
DECLARE p regclass;
BEGIN
  FOR p IN SELECT i.inhrelid::regclass FROM pg_inherits i
           WHERE i.inhparent = 'compartido.registro_auditoria'::regclass
  LOOP
    EXECUTE format('REVOKE UPDATE, DELETE, TRUNCATE ON %s FROM recuca_app', p);
  END LOOP;
END $rev_aud$;

-- Y para las particiones FUTURAS: ALTER DEFAULT PRIVILEGES concedería UPDATE a
-- recuca_app sobre cualquier tabla nueva del esquema compartido, incluida una
-- partición creada el año que viene. Esta función es el único camino admitido
-- para crear particiones de la bitácora: crea el rango y deja los privilegios
-- correctos en el mismo acto, de modo que el invariante no dependa de que quien
-- opere la base recuerde revocar.
CREATE FUNCTION compartido.crear_particion_auditoria(p_anio integer)
RETURNS text
LANGUAGE plpgsql
AS $crear$
DECLARE v_nombre text := format('registro_auditoria_%s', p_anio);
BEGIN
  -- Nota operativa: la bitácora tiene partición DEFAULT (registro_auditoria_futuro).
  -- Si esa partición ya contiene filas del año que se va a crear, PostgreSQL
  -- rechaza el CREATE ... PARTITION OF. Por eso la partición del año siguiente
  -- se crea ANTES de que empiece, no después. La tarea programada que la crea
  -- debe ejecutarse en el último trimestre del año en curso.
  IF p_anio < 2026 OR p_anio > 2200 THEN
    RAISE EXCEPTION 'Año fuera de rango razonable: %', p_anio;
  END IF;
  IF EXISTS (SELECT 1 FROM pg_class c JOIN pg_namespace n ON n.oid=c.relnamespace
             WHERE n.nspname='compartido' AND c.relname=v_nombre) THEN
    RETURN format('La partición %s ya existía; no se hizo nada.', v_nombre);
  END IF;
  EXECUTE format(
    'CREATE TABLE compartido.%I PARTITION OF compartido.registro_auditoria
       FOR VALUES FROM (%L) TO (%L)',
    v_nombre, format('%s-01-01 00:00:00+00', p_anio), format('%s-01-01 00:00:00+00', p_anio + 1));
  EXECUTE format('REVOKE ALL ON compartido.%I FROM recuca_app', v_nombre);
  EXECUTE format('GRANT SELECT, INSERT ON compartido.%I TO recuca_app', v_nombre);
  EXECUTE format('GRANT SELECT ON compartido.%I TO recuca_lectura', v_nombre);
  EXECUTE format('GRANT ALL ON compartido.%I TO recuca_migracion', v_nombre);
  RETURN format('Partición %s creada con privilegios de solo inserción.', v_nombre);
END $crear$;
COMMENT ON FUNCTION compartido.crear_particion_auditoria(integer) IS
'Crea la partición anual de la bitácora y aplica en el mismo acto los privilegios de solo inserción (RN-07, INV-AUD-01). Es el único camino admitido para crear particiones: hacerlo con un CREATE TABLE suelto haría que ALTER DEFAULT PRIVILEGES concediera UPDATE a recuca_app sobre la partición nueva y el invariante de bitácora inmutable quedaría roto sin que nadie lo notara.';
REVOKE EXECUTE ON FUNCTION compartido.crear_particion_auditoria(integer) FROM PUBLIC;
GRANT  EXECUTE ON FUNCTION compartido.crear_particion_auditoria(integer) TO recuca_migracion;
-- RF-FIR-02, INV-FIR-11: la evidencia de firma no se modifica jamás.
REVOKE UPDATE ON firma.firmante FROM recuca_app;
GRANT  UPDATE (estado, notificado_en, evidencia_identidad, evidencia_fecha_hora,
               evidencia_datos_proveedor, evidencia_huella_documento, motivo_rechazo)
       ON firma.firmante TO recuca_app;
-- INV-IND-S-03: las mediciones históricas no se modifican.
REVOKE UPDATE ON sst.medicion_indicador FROM recuca_app;
-- El historial no destructivo no admite modificación una vez escrito, salvo la
-- bandera que desmarca la versión anterior.
REVOKE UPDATE ON documental.version_documento  FROM recuca_app;
REVOKE UPDATE ON biblioteca.version_archivo    FROM recuca_app;
REVOKE UPDATE ON contratos.documento_contrato  FROM recuca_app;
GRANT  UPDATE (vigente) ON documental.version_documento TO recuca_app;
GRANT  UPDATE (vigente) ON biblioteca.version_archivo   TO recuca_app;
GRANT  UPDATE (vigente) ON contratos.documento_contrato TO recuca_app;

-- ============================================================================
-- PROPIEDAD DE LOS OBJETOS
-- ----------------------------------------------------------------------------
-- Modelo de despliegue: recuca_migracion es el DUEÑO de todo el esquema y la
-- única identidad que aplica DDL (Flyway se conecta con ella). recuca_app solo
-- tiene DML acotado y recuca_lectura solo SELECT. Esta separación es la que
-- sostiene RN-19 y OWASP A05: aunque la aplicación quedara comprometida, no
-- puede alterar su propia estructura, quitarse una restricción ni borrar la
-- bitácora, porque no es dueña de nada.
--
-- El bloque se ejecuta al final y de forma idempotente para que la propiedad
-- sea la correcta INDEPENDIENTEMENTE de con qué identidad se cargue el script:
-- si se carga como superusuario (caso típico en local o en la primera puesta en
-- marcha), sin esto los objetos quedarían del superusuario y operaciones que
-- exigen ser dueño —como adjuntar una partición nueva a la bitácora— fallarían
-- después en producción con un error difícil de diagnosticar.
DO $owner2$
DECLARE
  v_esquemas text[] := ARRAY['compartido','seguridad','empleados','documental','contratos',
                             'novedades','asistencia','seguridad_social','notificaciones',
                             'biblioteca','matrices','firma','capacitaciones','sst','reportes'];
  s text; r record;
BEGIN
  FOREACH s IN ARRAY v_esquemas LOOP
    EXECUTE format('ALTER SCHEMA %I OWNER TO recuca_migracion', s);
  END LOOP;

  FOR r IN SELECT n.nspname, c.relname, c.relkind
           FROM pg_class c JOIN pg_namespace n ON n.oid = c.relnamespace
           WHERE n.nspname = ANY (v_esquemas) AND c.relkind IN ('r','p','v','S')
           ORDER BY CASE c.relkind WHEN 'p' THEN 1 WHEN 'r' THEN 2 ELSE 3 END
  LOOP
    IF r.relkind = 'v' THEN
      EXECUTE format('ALTER VIEW %I.%I OWNER TO recuca_migracion', r.nspname, r.relname);
    ELSIF r.relkind = 'S' THEN
      -- Las secuencias de columnas IDENTITY siguen a su tabla y no admiten
      -- ALTER SEQUENCE OWNER TO por separado; se omiten a propósito.
      CONTINUE;
    ELSE
      EXECUTE format('ALTER TABLE %I.%I OWNER TO recuca_migracion', r.nspname, r.relname);
    END IF;
  END LOOP;

  FOR r IN SELECT n.nspname, p.oid::regprocedure AS firma
           FROM pg_proc p JOIN pg_namespace n ON n.oid = p.pronamespace
           WHERE n.nspname = ANY (v_esquemas)
  LOOP
    EXECUTE format('ALTER FUNCTION %s OWNER TO recuca_migracion', r.firma);
  END LOOP;
END $owner2$;
