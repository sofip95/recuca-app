-- ============================================================================
-- V17 · M15 Firma Digital: nombre del documento y copia propia del archivo
-- Recuca — SG de SST y RRHH · esquema físico v2.0 · PostgreSQL 18 (DEC-041)
-- Migración generada desde el esquema verificado; NO editar una migración ya
-- aplicada: los cambios van en una migración nueva (Flyway calcula la suma de
-- verificación de cada archivo y falla si un archivo aplicado cambia).
--
-- Hasta ahora CU-122 enviaba los bytes al proveedor (OpenSign) y no guardaba
-- ninguna copia propia: si el proveedor se cae o se reinstala, el documento
-- que alguien firmó no queda en ningún lado de Recuca. Las seis columnas de
-- este archivo son aditivas y nulas por diseño: las solicitudes ya enviadas
-- antes de esta migración no tienen ni nombre ni archivo propio, y eso es
-- correcto — nunca lo tuvieron.
-- ============================================================================

ALTER TABLE firma.solicitud_firma
    ADD COLUMN nombre_documento      varchar(150),
    ADD COLUMN archivo_ruta          varchar(500),
    ADD COLUMN archivo_nombre_original varchar(255),
    ADD COLUMN archivo_formato       varchar(10),
    ADD COLUMN archivo_tamano_bytes  bigint,
    ADD COLUMN archivo_hash          char(64);

COMMENT ON COLUMN firma.solicitud_firma.nombre_documento IS
    'Etiqueta legible para pantalla (p. ej. "Carta de recomendación"); libre, no referencia ningún catálogo.';
COMMENT ON COLUMN firma.solicitud_firma.archivo_ruta IS
    'Referencia de AlmacenDeArchivos (DEC-042, DEC-155): la copia propia de Recuca del documento enviado a firmar, independiente de lo que OpenSign conserve.';
