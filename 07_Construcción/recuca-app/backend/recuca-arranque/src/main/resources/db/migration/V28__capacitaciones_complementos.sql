-- ============================================================================
-- V28 · Complementos del esquema capacitaciones para construir M09 (DEC-205)
--
-- V8 creó las 14 tablas de M09 desde el MER, antes de construir el módulo. Al
-- construirlo aparecieron seis cosas que esas tablas no podían guardar; van
-- aquí, sin tocar V8 (Flyway rechaza un archivo aplicado que cambie):
--
--   1. actividad_area: el público «por área» no tenía dónde guardar QUÉ áreas
--      (area_dependencia es texto libre en empleados.cargo).
--   2. ventana_hora_inicio/fin en actividad: CU-071 paso 3 pide la ventana al
--      programar, cuando la fecha concreta de cada sesión todavía no se sabe.
--   3. convocatoria_sesion: el envío por destinatario (CU-074 FE-01, FE-02,
--      FA-01, criterio 3) y la lista de convocados EN EL MOMENTO de la sesión
--      (CU-071 FA-03).
--   4. codigo_qr_anterior: distinguir un QR regenerado (CU-075 FE-02) de uno
--      que nunca existió.
--   5. CANCELADA en sesion_actividad: reprogramar (CU-071 FA-02) sin borrar.
--   6. El examen de la inducción es nativo (DEC-205): el cuestionario puede
--      pertenecer a una inducción, y el resultado guarda su versión y sus
--      respuestas. Más el registro de avisos de inducción pendiente.
--
-- Y dos tipos de notificación nuevos para la inducción.
-- ============================================================================

-- 1 · Público por área ----------------------------------------------------------
CREATE TABLE capacitaciones.actividad_area (
    actividad_id bigint       NOT NULL REFERENCES capacitaciones.actividad(id) ON DELETE RESTRICT,
    area         varchar(120) NOT NULL,
    PRIMARY KEY (actividad_id, area)
);
COMMENT ON TABLE  capacitaciones.actividad_area IS 'Áreas que definen el público objetivo cuando este es POR_AREA (CU-071 paso 4). El área se compara contra empleados.cargo.area_dependencia del cargo actual del empleado (RN-21).';
COMMENT ON COLUMN capacitaciones.actividad_area.actividad_id IS 'Actividad cuyo público se define.';
COMMENT ON COLUMN capacitaciones.actividad_area.area IS 'Área convocada, tal como figura en el catálogo de cargos.';

-- 2 · Ventana horaria de la actividad -----------------------------------------
ALTER TABLE capacitaciones.actividad
    ADD COLUMN ventana_hora_inicio time,
    ADD COLUMN ventana_hora_fin    time,
    ADD COLUMN creada_en           timestamptz NOT NULL DEFAULT now(),
    ADD CONSTRAINT ck_actividad_ventana_horaria
        CHECK ((ventana_hora_inicio IS NULL) = (ventana_hora_fin IS NULL)
               AND (ventana_hora_fin IS NULL OR ventana_hora_fin > ventana_hora_inicio));
COMMENT ON COLUMN capacitaciones.actividad.ventana_hora_inicio IS 'Hora de apertura de la ventana de validez del QR, común a las sesiones (CU-071 paso 3, RF-CAP-10). Al fijar la fecha de una sesión se convierte en sesion_actividad.ventana_inicio.';
COMMENT ON COLUMN capacitaciones.actividad.ventana_hora_fin IS 'Hora de cierre de la ventana. CU-071 FE-02: no puede terminar antes de comenzar.';
COMMENT ON COLUMN capacitaciones.actividad.creada_en IS 'Instante de programación de la actividad.';

-- 3 · Convocatoria por sesión y destinatario ----------------------------------
CREATE TABLE capacitaciones.convocatoria_sesion (
    id                  bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    sesion_actividad_id bigint       NOT NULL REFERENCES capacitaciones.sesion_actividad(id) ON DELETE RESTRICT,
    empleado_id         bigint       NOT NULL REFERENCES empleados.empleado(id) ON DELETE RESTRICT,
    tipo                varchar(15)  NOT NULL,
    notificacion        varchar(15)  NOT NULL,
    correo              varchar(15)  NOT NULL,
    detalle             varchar(500),
    enviada_en          timestamptz  NOT NULL DEFAULT now(),
    enviada_por         bigint       REFERENCES seguridad.cuenta_acceso(id) ON DELETE RESTRICT,
    CONSTRAINT ck_convocatoria_tipo         CHECK (tipo IN ('CONVOCATORIA','REENVIO','RECORDATORIO')),
    CONSTRAINT ck_convocatoria_notificacion CHECK (notificacion IN ('GENERADA','SIN_CUENTA','FALLIDA')),
    CONSTRAINT ck_convocatoria_correo       CHECK (correo IN ('ENVIADO','FALLIDO','NO_CONFIGURADO'))
);
COMMENT ON TABLE  capacitaciones.convocatoria_sesion IS 'Cada envío de la convocatoria de una sesión a un empleado (CU-074): la notificación interna (CU-119) y el correo con el QR, cada uno con su resultado. Las filas CONVOCATORIA son la lista de convocados de la sesión, resuelta en el momento de convocar (CU-071 FA-03); REENVIO (FA-01) y RECORDATORIO no generan un QR nuevo.';
COMMENT ON COLUMN capacitaciones.convocatoria_sesion.id IS 'Clave primaria técnica.';
COMMENT ON COLUMN capacitaciones.convocatoria_sesion.sesion_actividad_id IS 'Sesión convocada.';
COMMENT ON COLUMN capacitaciones.convocatoria_sesion.empleado_id IS 'Empleado destinatario.';
COMMENT ON COLUMN capacitaciones.convocatoria_sesion.tipo IS 'CONVOCATORIA (manual o el día anterior), REENVIO a un destinatario (FA-01) o RECORDATORIO del mismo día a quien no ha confirmado (DEC-205).';
COMMENT ON COLUMN capacitaciones.convocatoria_sesion.notificacion IS 'Resultado de la notificación interna: SIN_CUENTA si el empleado no tiene cuenta habilitada.';
COMMENT ON COLUMN capacitaciones.convocatoria_sesion.correo IS 'Resultado del correo: NO_CONFIGURADO si el sistema no tiene servidor SMTP (CU-074 FE-02).';
COMMENT ON COLUMN capacitaciones.convocatoria_sesion.detalle IS 'Motivo del fallo, cuando lo hubo.';
COMMENT ON COLUMN capacitaciones.convocatoria_sesion.enviada_en IS 'Instante del envío.';
COMMENT ON COLUMN capacitaciones.convocatoria_sesion.enviada_por IS 'Cuenta administradora que convocó; nula cuando lo hizo la tarea programada.';

CREATE INDEX ix_convocatoria_sesion_empleado ON capacitaciones.convocatoria_sesion (sesion_actividad_id, empleado_id);
CREATE INDEX ix_convocatoria_empleado        ON capacitaciones.convocatoria_sesion (empleado_id);

-- 4 · Códigos QR invalidados ----------------------------------------------------
CREATE TABLE capacitaciones.codigo_qr_anterior (
    codigo              varchar(64)  PRIMARY KEY,
    sesion_actividad_id bigint       NOT NULL REFERENCES capacitaciones.sesion_actividad(id) ON DELETE RESTRICT,
    invalidado_en       timestamptz  NOT NULL DEFAULT now(),
    invalidado_por      bigint       REFERENCES seguridad.cuenta_acceso(id) ON DELETE RESTRICT
);
COMMENT ON TABLE  capacitaciones.codigo_qr_anterior IS 'Códigos QR que una regeneración invalidó (CU-073 FA-01). Permiten responder «este código ya no es válido, pida el vigente» (CU-075 FE-02) en vez de «no existe». Las asistencias registradas con ellos se conservan.';
COMMENT ON COLUMN capacitaciones.codigo_qr_anterior.codigo IS 'Código invalidado.';
COMMENT ON COLUMN capacitaciones.codigo_qr_anterior.sesion_actividad_id IS 'Sesión a la que pertenecía.';
COMMENT ON COLUMN capacitaciones.codigo_qr_anterior.invalidado_en IS 'Instante de la regeneración.';
COMMENT ON COLUMN capacitaciones.codigo_qr_anterior.invalidado_por IS 'Cuenta administradora que regeneró.';

-- 5 · Sesión cancelada por reprogramación ---------------------------------------
ALTER TABLE capacitaciones.sesion_actividad DROP CONSTRAINT ck_sesion_estado;
ALTER TABLE capacitaciones.sesion_actividad ADD CONSTRAINT ck_sesion_estado
    CHECK (estado IN ('PROGRAMADA','EJECUTADA','CANCELADA'));
COMMENT ON COLUMN capacitaciones.sesion_actividad.estado IS 'PROGRAMADA, EJECUTADA o CANCELADA. Cargar evidencias o la primera confirmación por QR la marcan como ejecutada (CU-080 paso 5, DEC-205). CANCELADA: el mes se quitó al reprogramar (CU-071 FA-02); la fila se conserva (RN-19) y no cuenta en el porcentaje de ejecución.';

-- 6 · Examen nativo de la inducción ---------------------------------------------
ALTER TABLE capacitaciones.cuestionario ALTER COLUMN actividad_id DROP NOT NULL;
ALTER TABLE capacitaciones.cuestionario
    ADD COLUMN induccion_id bigint REFERENCES capacitaciones.induccion(id) ON DELETE RESTRICT,
    ADD CONSTRAINT ck_cuestionario_duenno CHECK ((actividad_id IS NULL) <> (induccion_id IS NULL)),
    ADD CONSTRAINT uq_cuestionario_version_induccion UNIQUE (induccion_id, numero_version);
CREATE UNIQUE INDEX uq_cuestionario_vigente_induccion ON capacitaciones.cuestionario (induccion_id) WHERE vigente;
COMMENT ON COLUMN capacitaciones.cuestionario.actividad_id IS 'Actividad a la que pertenece; nula si es el examen de una inducción.';
COMMENT ON COLUMN capacitaciones.cuestionario.induccion_id IS 'Inducción cuyo examen es este cuestionario (CU-082, DEC-205). Exactamente uno de actividad_id e induccion_id.';
COMMENT ON INDEX  capacitaciones.uq_cuestionario_vigente_induccion IS 'Una sola versión vigente del examen por inducción.';

ALTER TABLE capacitaciones.resultado_induccion
    ADD COLUMN cuestionario_id bigint REFERENCES capacitaciones.cuestionario(id) ON DELETE RESTRICT,
    ADD COLUMN aprueba_minimo  boolean,
    ADD COLUMN motivo_registro_manual varchar(500);
COMMENT ON COLUMN capacitaciones.resultado_induccion.cuestionario_id IS 'Versión del examen presentada, que hace interpretable el puntaje. Nula en el registro manual.';
COMMENT ON COLUMN capacitaciones.resultado_induccion.aprueba_minimo IS 'Resultado frente al mínimo; nulo si el examen no define mínimo.';
COMMENT ON COLUMN capacitaciones.resultado_induccion.motivo_registro_manual IS 'Motivo opcional del registro manual (CU-082 FA-02).';

CREATE TABLE capacitaciones.respuesta_induccion (
    resultado_induccion_id bigint NOT NULL REFERENCES capacitaciones.resultado_induccion(id) ON DELETE RESTRICT,
    pregunta_quiz_id       bigint NOT NULL REFERENCES capacitaciones.pregunta_quiz(id) ON DELETE RESTRICT,
    opcion_pregunta_id     bigint NOT NULL REFERENCES capacitaciones.opcion_pregunta(id) ON DELETE RESTRICT,
    PRIMARY KEY (resultado_induccion_id, pregunta_quiz_id)
);
COMMENT ON TABLE  capacitaciones.respuesta_induccion IS 'Respuestas del empleado al examen de inducción. Mismo papel que respuesta_quiz para las actividades.';
COMMENT ON COLUMN capacitaciones.respuesta_induccion.resultado_induccion_id IS 'Resultado al que pertenece la respuesta.';
COMMENT ON COLUMN capacitaciones.respuesta_induccion.pregunta_quiz_id IS 'Pregunta respondida.';
COMMENT ON COLUMN capacitaciones.respuesta_induccion.opcion_pregunta_id IS 'Opción seleccionada.';

CREATE TABLE capacitaciones.aviso_induccion (
    induccion_id       bigint      NOT NULL REFERENCES capacitaciones.induccion(id) ON DELETE RESTRICT,
    periodo_laboral_id bigint      NOT NULL REFERENCES empleados.periodo_laboral(id) ON DELETE RESTRICT,
    avisado_en         timestamptz NOT NULL DEFAULT now(),
    PRIMARY KEY (induccion_id, periodo_laboral_id)
);
COMMENT ON TABLE  capacitaciones.aviso_induccion IS 'Qué periodos laborales ya recibieron el aviso de inducción pendiente. Por periodo y no por empleado: quien reingresa recibe el aviso de nuevo (CU-082 FA-01, RN-13).';
COMMENT ON COLUMN capacitaciones.aviso_induccion.induccion_id IS 'Inducción avisada.';
COMMENT ON COLUMN capacitaciones.aviso_induccion.periodo_laboral_id IS 'Periodo laboral del empleado avisado.';
COMMENT ON COLUMN capacitaciones.aviso_induccion.avisado_en IS 'Instante del aviso.';

ALTER TABLE capacitaciones.induccion ADD COLUMN creada_en timestamptz NOT NULL DEFAULT now();
COMMENT ON COLUMN capacitaciones.induccion.creada_en IS 'Instante de creación.';

-- Tipos de notificación de la inducción ---------------------------------------
ALTER TABLE notificaciones.notificacion DROP CONSTRAINT ck_notificacion_tipo;
ALTER TABLE notificaciones.notificacion ADD CONSTRAINT ck_notificacion_tipo CHECK (tipo IN (
    'CONTRATO_PROXIMO_A_VENCER','DOCUMENTO_PROXIMO_A_VENCER','SOLICITUD_AUSENTISMO_PENDIENTE',
    'SOLICITUD_AUSENTISMO_RESUELTA','EXAMEN_MEDICO_PROXIMO','ACTIVIDAD_PROGRAMADA',
    'SOLICITUD_HABILITACION','SEGURIDAD_DE_CUENTA','FIRMA_PENDIENTE','RETIRO_PROCESADO',
    'PERIODO_DE_PRUEBA_POR_VENCER','INDUCCION_PENDIENTE','RESULTADO_DE_INDUCCION'));

-- Privilegios y propiedad -------------------------------------------------------
-- Ninguna migración posterior a V12 había creado tablas. Los privilegios por
-- omisión de V12 dependen de qué rol ejecute la migración; se conceden de forma
-- explícita para no depender de eso. Sin DELETE (RN-19, criterio C6).
DO $priv28$
DECLARE t text;
BEGIN
  FOREACH t IN ARRAY ARRAY['actividad_area','convocatoria_sesion','codigo_qr_anterior',
                           'respuesta_induccion','aviso_induccion']
  LOOP
    EXECUTE format('ALTER TABLE capacitaciones.%I OWNER TO recuca_migracion', t);
    EXECUTE format('GRANT SELECT, INSERT, UPDATE ON capacitaciones.%I TO recuca_app', t);
    EXECUTE format('GRANT SELECT ON capacitaciones.%I TO recuca_lectura', t);
  END LOOP;
END $priv28$;

-- Las respuestas y los códigos invalidados no se modifican una vez escritos.
REVOKE UPDATE ON capacitaciones.respuesta_induccion FROM recuca_app;
REVOKE UPDATE ON capacitaciones.codigo_qr_anterior  FROM recuca_app;
REVOKE UPDATE ON capacitaciones.aviso_induccion     FROM recuca_app;
