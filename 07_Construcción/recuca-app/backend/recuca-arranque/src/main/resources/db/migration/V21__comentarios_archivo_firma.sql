-- ============================================================================
-- V21 · Comentarios faltantes de V17 (firma.solicitud_firma)
--
-- MigracionesTest.todoEstaDocumentado() encontró 4 columnas de V17 sin
-- COMMENT ON COLUMN: archivo_nombre_original, archivo_formato,
-- archivo_tamano_bytes y archivo_hash. Son las mismas cuatro columnas que ya
-- existen, con el mismo significado, en contratos.version_plantilla (V5):
-- se documentan igual.
-- ============================================================================

COMMENT ON COLUMN firma.solicitud_firma.archivo_nombre_original IS 'Nombre original del archivo enviado a firmar.';
COMMENT ON COLUMN firma.solicitud_firma.archivo_formato         IS 'Formato de la lista cerrada del sistema (DEC-030).';
COMMENT ON COLUMN firma.solicitud_firma.archivo_tamano_bytes    IS 'Tamaño en bytes. El límite máximo depende del hosting (DEC-038) y se aplica en la aplicación.';
COMMENT ON COLUMN firma.solicitud_firma.archivo_hash            IS 'Huella SHA-256.';
