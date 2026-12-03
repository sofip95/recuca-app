-- ============================================================================
-- V25 · Periodo de prueba del contrato (ampliación de CU-031/CU-032), con
-- alertas antes de que venza (ampliación de CU-037)
--
-- A pedido directo de Sofía: al registrar (o renovar) un contrato, el
-- administrador puede indicar cuánto dura el periodo de prueba de ese
-- empleado, contado desde la fecha de inicio del contrato. Es opcional
-- (RF-CON-01 no distingue por tipo de contrato quién lo necesita, y M04 sigue
-- simplificado, DEC-097): mismo patrón que tiene_vencimiento/fecha_terminacion
-- —indicador booleano más datos ligados por invariante, reforzada aquí y en
-- el dominio—, no el de fecha_terminacion directa, porque lo que el
-- administrador diligencia es una DURACIÓN («2 meses»), no una fecha.
--
-- fecha_fin_periodo_de_prueba es una columna generada (igual que `vigencia`
-- ya lo es en esta misma tabla): se deriva de fecha_inicio + duración/unidad
-- una sola vez, consultable e indexable, en vez de que cada caso de uso repita
-- la aritmética de meses-vs-días (DEC-035: un mes no son 30 días).
-- ============================================================================

ALTER TABLE contratos.contrato
    ADD COLUMN tiene_periodo_de_prueba    boolean NOT NULL DEFAULT false,
    ADD COLUMN duracion_periodo_de_prueba integer,
    ADD COLUMN unidad_periodo_de_prueba   varchar(20);

ALTER TABLE contratos.contrato
    ADD COLUMN fecha_fin_periodo_de_prueba date GENERATED ALWAYS AS (
        CASE unidad_periodo_de_prueba
            WHEN 'MESES'           THEN (fecha_inicio + (duracion_periodo_de_prueba * INTERVAL '1 month'))::date
            WHEN 'DIAS_CALENDARIO' THEN fecha_inicio + duracion_periodo_de_prueba
            ELSE NULL
        END
    ) STORED;

ALTER TABLE contratos.contrato ADD CONSTRAINT ck_contrato_periodo_prueba
    CHECK (tiene_periodo_de_prueba = (duracion_periodo_de_prueba IS NOT NULL AND unidad_periodo_de_prueba IS NOT NULL));
ALTER TABLE contratos.contrato ADD CONSTRAINT ck_contrato_periodo_prueba_unidad
    CHECK (unidad_periodo_de_prueba IS NULL OR unidad_periodo_de_prueba IN ('DIAS_CALENDARIO','MESES'));
ALTER TABLE contratos.contrato ADD CONSTRAINT ck_contrato_periodo_prueba_cantidad
    CHECK (duracion_periodo_de_prueba IS NULL OR duracion_periodo_de_prueba > 0);
-- El periodo de prueba es parte del contrato: no tiene sentido que dure más
-- que el contrato mismo (solo aplica cuando el contrato sí tiene una fecha
-- de terminación pactada; uno indefinido no tiene con qué comparar).
ALTER TABLE contratos.contrato ADD CONSTRAINT ck_contrato_periodo_prueba_dentro_del_plazo
    CHECK (fecha_fin_periodo_de_prueba IS NULL OR fecha_terminacion IS NULL
           OR fecha_fin_periodo_de_prueba <= fecha_terminacion);

CREATE INDEX ix_contrato_periodo_prueba ON contratos.contrato (fecha_fin_periodo_de_prueba)
    WHERE estado = 'VIGENTE' AND tiene_periodo_de_prueba;

COMMENT ON COLUMN contratos.contrato.tiene_periodo_de_prueba    IS 'Si el administrador fijó un periodo de prueba para este contrato. Opcional (ampliación de CU-031/CU-032, V25).';
COMMENT ON COLUMN contratos.contrato.duracion_periodo_de_prueba IS 'Cuánto dura, en la unidad de unidad_periodo_de_prueba. Nulo si tiene_periodo_de_prueba es falso.';
COMMENT ON COLUMN contratos.contrato.unidad_periodo_de_prueba   IS 'DIAS_CALENDARIO o MESES, mismo vocabulario que notificaciones.hito_anticipacion.unidad (DEC-035: un mes no son 30 días).';
COMMENT ON COLUMN contratos.contrato.fecha_fin_periodo_de_prueba IS 'Derivada: fecha_inicio + duración/unidad. Columna generada, igual que vigencia en esta misma tabla — no se diligencia a mano, el caso de uso corregirla recalcula duración/unidad, nunca esta fecha directamente.';
COMMENT ON INDEX contratos.ix_contrato_periodo_prueba IS 'CU-037 ampliado: candidatos a la verificación de periodo de prueba por vencer, mismo criterio que ix_contrato_vencimiento.';

-- ----------------------------------------------------------------------------
-- El vencimiento del periodo de prueba es un vencimiento DISTINTO del fin del
-- contrato (mismo contrato_id, otra fecha): necesita su propio literal en
-- entidad_tipo para no chocar con 'CONTRATO' en la UNIQUE
-- (entidad_tipo, entidad_id, hito_cantidad, hito_unidad) si coincidieran
-- cantidad/unidad de los dos vencimientos de un mismo contrato.
--
-- hito_cantidad también se relaja a >= 0: a pedido directo de Sofía, el
-- periodo de prueba avisa también EL DÍA EXACTO en que se cumple (no solo
-- antes), y ese aviso se modela como el hito "0 DIAS_CALENDARIO antes" —
-- mismo mecanismo de RegistroDeAvisosDeVencimiento, sin tabla aparte.
-- ----------------------------------------------------------------------------
ALTER TABLE compartido.aviso_vencimiento_emitido DROP CONSTRAINT ck_aviso_entidad;
ALTER TABLE compartido.aviso_vencimiento_emitido ADD CONSTRAINT ck_aviso_entidad
    CHECK (entidad_tipo IN ('DOCUMENTO','CONTRATO','EVALUACION_MEDICA','ACTIVIDAD','SOLICITUD_HABILITACION','PERIODO_DE_PRUEBA'));

ALTER TABLE compartido.aviso_vencimiento_emitido DROP CONSTRAINT ck_aviso_cantidad;
ALTER TABLE compartido.aviso_vencimiento_emitido ADD CONSTRAINT ck_aviso_cantidad
    CHECK (hito_cantidad >= 0);

ALTER TABLE notificaciones.notificacion DROP CONSTRAINT ck_notificacion_tipo;
ALTER TABLE notificaciones.notificacion ADD CONSTRAINT ck_notificacion_tipo CHECK (tipo IN (
    'CONTRATO_PROXIMO_A_VENCER','DOCUMENTO_PROXIMO_A_VENCER','SOLICITUD_AUSENTISMO_PENDIENTE',
    'SOLICITUD_AUSENTISMO_RESUELTA','EXAMEN_MEDICO_PROXIMO','ACTIVIDAD_PROGRAMADA',
    'SOLICITUD_HABILITACION','SEGURIDAD_DE_CUENTA','FIRMA_PENDIENTE','RETIRO_PROCESADO',
    'PERIODO_DE_PRUEBA_POR_VENCER'));
