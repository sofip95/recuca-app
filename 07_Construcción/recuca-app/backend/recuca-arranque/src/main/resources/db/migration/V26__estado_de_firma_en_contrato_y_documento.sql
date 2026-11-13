-- ============================================================================
-- V26 · Reflejo de la firma digital en el contrato (CU-035) y en el documento
-- de la ficha (DEC-200)
--
-- La prueba en vivo del 13 nov 2026 (DEC-199, solicitudes #16 y #17) mostró
-- que un rechazo en OpenSign no se veía fuera de M15: el contrato seguía igual
-- y el documento rechazado seguía VIGENTE en la ficha, sin ninguna marca.
-- SolicitudDeFirmaResuelta se publicaba, pero nadie lo escuchaba.
--
-- Cada módulo guarda su propio reflejo (no se deriva de firma.solicitud_firma
-- en cada consulta, mismo motivo que ya daba el comentario de
-- pendiente_de_firma en V5: firma depende de contratos y documental, no al
-- revés). Lo mantiene ReaccionesAlEstadoDeFirma con los eventos
-- SolicitudDeFirmaEnviada y SolicitudDeFirmaResuelta.
--
-- estado_firma nulo = nunca se envió a firma. pendiente_de_firma (V5) se
-- mantiene y queda atada a estado_firma por CHECK.
-- ============================================================================

ALTER TABLE contratos.contrato
    ADD COLUMN estado_firma         varchar(20),
    ADD COLUMN motivo_rechazo_firma varchar(1000);

ALTER TABLE documental.documento_empleado
    ADD COLUMN estado_firma         varchar(20),
    ADD COLUMN motivo_rechazo_firma varchar(1000);

-- Datos existentes: la última solicitud que llegó al proveedor (las FALLIDA
-- nunca pusieron el documento en circulación) de cada contrato y documento.
WITH ultima AS (
    SELECT DISTINCT ON (s.documento_tipo, s.documento_id)
           s.documento_tipo, s.documento_id,
           CASE s.estado
               WHEN 'PENDIENTE_DE_FIRMA'   THEN 'PENDIENTE'
               WHEN 'FIRMADO'              THEN 'FIRMADO'
               WHEN 'RECHAZADO'            THEN 'RECHAZADO'
               WHEN 'CANCELADA_POR_RETIRO' THEN 'CANCELADA'
           END AS estado_firma,
           (SELECT f.motivo_rechazo FROM firma.firmante f
             WHERE f.solicitud_firma_id = s.id AND f.estado = 'RECHAZADO'
             ORDER BY f.orden LIMIT 1) AS motivo
      FROM firma.solicitud_firma s
     WHERE s.documento_tipo IN ('CONTRATO', 'DOCUMENTO_EMPLEADO')
       AND s.estado <> 'FALLIDA'
     ORDER BY s.documento_tipo, s.documento_id, s.id DESC
)
UPDATE contratos.contrato c
   SET estado_firma = u.estado_firma,
       motivo_rechazo_firma = CASE WHEN u.estado_firma = 'RECHAZADO'
                                   THEN coalesce(u.motivo, 'Rechazado por el firmante') END,
       pendiente_de_firma = (u.estado_firma = 'PENDIENTE')
  FROM ultima u
 WHERE u.documento_tipo = 'CONTRATO' AND u.documento_id = c.id;

WITH ultima AS (
    SELECT DISTINCT ON (s.documento_id)
           s.documento_id,
           CASE s.estado
               WHEN 'PENDIENTE_DE_FIRMA'   THEN 'PENDIENTE'
               WHEN 'FIRMADO'              THEN 'FIRMADO'
               WHEN 'RECHAZADO'            THEN 'RECHAZADO'
               WHEN 'CANCELADA_POR_RETIRO' THEN 'CANCELADA'
           END AS estado_firma,
           (SELECT f.motivo_rechazo FROM firma.firmante f
             WHERE f.solicitud_firma_id = s.id AND f.estado = 'RECHAZADO'
             ORDER BY f.orden LIMIT 1) AS motivo
      FROM firma.solicitud_firma s
     WHERE s.documento_tipo = 'DOCUMENTO_EMPLEADO'
       AND s.estado <> 'FALLIDA'
     ORDER BY s.documento_id, s.id DESC
)
UPDATE documental.documento_empleado d
   SET estado_firma = u.estado_firma,
       motivo_rechazo_firma = CASE WHEN u.estado_firma = 'RECHAZADO'
                                   THEN coalesce(u.motivo, 'Rechazado por el firmante') END
  FROM ultima u
 WHERE u.documento_id = d.id;

ALTER TABLE contratos.contrato ADD CONSTRAINT ck_contrato_estado_firma
    CHECK (estado_firma IS NULL OR estado_firma IN ('PENDIENTE','FIRMADO','RECHAZADO','CANCELADA'));
ALTER TABLE contratos.contrato ADD CONSTRAINT ck_contrato_rechazo_firma
    CHECK ((estado_firma IS NOT DISTINCT FROM 'RECHAZADO') = (motivo_rechazo_firma IS NOT NULL));
ALTER TABLE contratos.contrato ADD CONSTRAINT ck_contrato_pendiente_de_firma
    CHECK (pendiente_de_firma = (estado_firma IS NOT DISTINCT FROM 'PENDIENTE'));

ALTER TABLE documental.documento_empleado ADD CONSTRAINT ck_documento_estado_firma
    CHECK (estado_firma IS NULL OR estado_firma IN ('PENDIENTE','FIRMADO','RECHAZADO','CANCELADA'));
ALTER TABLE documental.documento_empleado ADD CONSTRAINT ck_documento_rechazo_firma
    CHECK ((estado_firma IS NOT DISTINCT FROM 'RECHAZADO') = (motivo_rechazo_firma IS NOT NULL));

COMMENT ON COLUMN contratos.contrato.estado_firma IS 'Reflejo de la firma digital del contrato (CU-035, DEC-200): PENDIENTE, FIRMADO, RECHAZADO o CANCELADA; nulo si nunca se envió a firma. Lo mantiene ReaccionesAlEstadoDeFirma con los eventos de M15.';
COMMENT ON COLUMN contratos.contrato.motivo_rechazo_firma IS 'Motivo del rechazo de la firma, copiado de firma.firmante.motivo_rechazo. Solo con estado_firma = RECHAZADO.';
COMMENT ON COLUMN contratos.contrato.pendiente_de_firma IS 'Indicador de documento en circulación (V5). Desde V26 es igual a estado_firma = PENDIENTE (ck_contrato_pendiente_de_firma). Se almacena en lugar de derivarse de firma.solicitud_firma para no invertir la dependencia entre contextos (Arquitectura.md §3).';
COMMENT ON COLUMN documental.documento_empleado.estado_firma IS 'Reflejo de la firma digital del documento (DEC-200): PENDIENTE, FIRMADO, RECHAZADO o CANCELADA; nulo si nunca se envió a firma. Un rechazo no retira el documento de la vista. Se borra al cargar una versión nueva.';
COMMENT ON COLUMN documental.documento_empleado.motivo_rechazo_firma IS 'Motivo del rechazo de la firma, copiado de firma.firmante.motivo_rechazo. Solo con estado_firma = RECHAZADO.';
