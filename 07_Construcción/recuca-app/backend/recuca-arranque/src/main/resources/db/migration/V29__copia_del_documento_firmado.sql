-- ============================================================================
-- V29 · Copia propia del PDF firmado (DEC-206)
--
-- La prueba en vivo del 26 nov 2026 (solicitud #19) mostró que «Descargar
-- documento» entregaba el archivo SIN firma: V17 (DEC-188) guardó la copia de
-- lo que se ENVIÓ a firma, pero el PDF firmado vivía solo dentro de OpenSign
-- (el sondeo lo descargaba un momento para calcular su huella y lo
-- descartaba). Si el proveedor se reinstala, ese archivo se pierde.
--
--   1. firma.solicitud_firma gana el quinteto archivo_firmado_*: lo llena el
--      sondeo (CU-123) cuando la solicitud queda FIRMADO; nulo mientras no.
--   2. documental.version_documento acepta el origen FIRMA_DIGITAL: si el
--      documento firmado es del catálogo, la copia firmada queda como versión
--      nueva del documento en la ficha (decisión de Sofía, 26 nov 2026).
--
-- Las solicitudes ya firmadas no se rellenan aquí: el sondeo las completa en
-- su siguiente vuelta, pidiéndole el PDF firmado al proveedor.
-- ============================================================================

ALTER TABLE firma.solicitud_firma
    ADD COLUMN archivo_firmado_ruta            varchar(512),
    ADD COLUMN archivo_firmado_nombre_original varchar(255),
    ADD COLUMN archivo_firmado_formato         varchar(6),
    ADD COLUMN archivo_firmado_tamano_bytes    bigint,
    ADD COLUMN archivo_firmado_hash            char(64);

ALTER TABLE firma.solicitud_firma ADD CONSTRAINT ck_solicitud_archivo_firmado_completo
    CHECK ((archivo_firmado_ruta IS NULL) = (archivo_firmado_nombre_original IS NULL)
       AND (archivo_firmado_ruta IS NULL) = (archivo_firmado_formato IS NULL)
       AND (archivo_firmado_ruta IS NULL) = (archivo_firmado_tamano_bytes IS NULL)
       AND (archivo_firmado_ruta IS NULL) = (archivo_firmado_hash IS NULL));
ALTER TABLE firma.solicitud_firma ADD CONSTRAINT ck_solicitud_archivo_firmado_solo_firmada
    CHECK (archivo_firmado_ruta IS NULL OR estado = 'FIRMADO');
ALTER TABLE firma.solicitud_firma ADD CONSTRAINT ck_solicitud_archivo_firmado_formato
    CHECK (archivo_firmado_formato IS NULL OR archivo_firmado_formato = 'PDF');
ALTER TABLE firma.solicitud_firma ADD CONSTRAINT ck_solicitud_archivo_firmado_tamano
    CHECK (archivo_firmado_tamano_bytes IS NULL OR archivo_firmado_tamano_bytes > 0);
ALTER TABLE firma.solicitud_firma ADD CONSTRAINT ck_solicitud_archivo_firmado_hash
    CHECK (archivo_firmado_hash IS NULL OR archivo_firmado_hash ~ '^[0-9a-f]{64}$');

COMMENT ON COLUMN firma.solicitud_firma.archivo_firmado_ruta IS 'Copia propia de Recuca del PDF ya firmado, tal como lo entregó el proveedor (DEC-206). Nula hasta que el sondeo la guarda; solo con estado FIRMADO.';
COMMENT ON COLUMN firma.solicitud_firma.archivo_firmado_nombre_original IS 'Nombre con que se descarga la copia firmada: el del original con el sufijo -firmado (DEC-206).';
COMMENT ON COLUMN firma.solicitud_firma.archivo_firmado_formato IS 'Siempre PDF: es el formato en que el proveedor entrega el documento firmado (DEC-206).';
COMMENT ON COLUMN firma.solicitud_firma.archivo_firmado_tamano_bytes IS 'Tamaño de la copia firmada, en bytes (DEC-206).';
COMMENT ON COLUMN firma.solicitud_firma.archivo_firmado_hash IS 'SHA-256 de la copia firmada, calculado por Recuca al guardarla (DEC-206).';

ALTER TABLE documental.version_documento DROP CONSTRAINT ck_version_origen;
ALTER TABLE documental.version_documento ADD CONSTRAINT ck_version_origen
    CHECK (origen IN ('ADMINISTRADOR', 'EMPLEADO_BAJO_SOLICITUD', 'FIRMA_DIGITAL'));

COMMENT ON COLUMN documental.version_documento.origen IS 'Quién cargó la versión: ADMINISTRADOR, EMPLEADO_BAJO_SOLICITUD (CU-023) o FIRMA_DIGITAL (la copia firmada que guarda M15 al completarse la firma, DEC-206; cargado_por nulo).';
