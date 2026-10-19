-- ============================================================================
-- V18 · M04 Contratos: el documento real del contrato
-- Recuca — SG de SST y RRHH · esquema físico v2.0 · PostgreSQL 18 (DEC-041)
-- Migración generada desde el esquema verificado; NO editar una migración ya
-- aplicada: los cambios van en una migración nueva (Flyway calcula la suma de
-- verificación de cada archivo y falla si un archivo aplicado cambia).
--
-- CU-031/CU-032 ahora admiten adjuntar el documento real del contrato (PDF o
-- Word ya redactado), como copia propia de Recuca (AlmacenDeArchivos,
-- DEC-155), mismo patrón de cinco columnas que firma.solicitud_firma (V17).
--
-- NO reutiliza contratos.documento_contrato: esa tabla exige
-- version_plantilla_id (CU-034/036, generación desde plantilla), que sigue
-- fuera de alcance (DEC-097). Estas columnas son para una subida manual, sin
-- plantilla de por medio. Aditivas y nulas: ningún contrato ya registrado
-- tenía archivo, y es correcto que siga sin tenerlo.
-- ============================================================================

ALTER TABLE contratos.contrato
    ADD COLUMN archivo_ruta             varchar(500),
    ADD COLUMN archivo_nombre_original  varchar(255),
    ADD COLUMN archivo_formato          varchar(10),
    ADD COLUMN archivo_tamano_bytes     bigint,
    ADD COLUMN archivo_hash             char(64);

COMMENT ON COLUMN contratos.contrato.archivo_ruta IS
    'Referencia de AlmacenDeArchivos (DEC-042, DEC-155): el documento real del contrato, subido a mano por el administrador (CU-031/CU-032). Nulo si todavía no se adjuntó.';
COMMENT ON COLUMN contratos.contrato.archivo_nombre_original IS
    'Nombre original del archivo subido.';
COMMENT ON COLUMN contratos.contrato.archivo_formato IS
    'PDF o DOCX, detectado por contenido (FormatoDeArchivo), no por extensión.';
COMMENT ON COLUMN contratos.contrato.archivo_tamano_bytes IS
    'Tamaño en bytes.';
COMMENT ON COLUMN contratos.contrato.archivo_hash IS
    'Huella SHA-256.';
