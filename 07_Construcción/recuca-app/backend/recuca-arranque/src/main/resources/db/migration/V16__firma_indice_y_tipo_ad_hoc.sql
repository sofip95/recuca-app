-- ============================================================================
-- V16 · M15 Firma Digital: índice de CU-124 y tipo de documento AD_HOC
-- Recuca — SG de SST y RRHH · esquema físico v2.0 · PostgreSQL 18 (DEC-041)
-- Migración generada desde el esquema verificado; NO editar una migración ya
-- aplicada: los cambios van en una migración nueva (Flyway calcula la suma de
-- verificación de cada archivo y falla si un archivo aplicado cambia).
--
-- El esquema firma.solicitud_firma/firma.firmante ya existe desde V7, con sus
-- CHECK, su índice único parcial (INV-FIR-01) y sus privilegios (V12). Esta
-- migración solo agrega dos cosas aditivas; no toca nada de lo ya construido.
-- ============================================================================

-- CU-124 ("el empleado consulta sus propios documentos firmados"): las dos
-- claves únicas de firma.firmante (solicitud_firma_id, cuenta_acceso_id) y
-- (solicitud_firma_id, orden) lideran con solicitud_firma_id; buscar por
-- cuenta_acceso_id sola no tenía índice de soporte.
CREATE INDEX ix_firmante_cuenta ON firma.firmante (cuenta_acceso_id);
COMMENT ON INDEX firma.ix_firmante_cuenta IS 'CU-124: listado de documentos que una cuenta firmó o debe firmar, sin recorrer toda la tabla.';

-- Punto de entrada manual/genérico de CU-122 mientras CU-034/035/036 (M04) no
-- existan en código (DEC-097): ninguno de los cinco tipos de documento ya
-- cerrados encaja con "el administrador sube un PDF suelto, sin que exista
-- todavía el flujo de contratos que lo generaría". AD_HOC se retira el día
-- que CU-034/035/036 se construyan y este punto de entrada deje de usarse.
ALTER TABLE firma.solicitud_firma DROP CONSTRAINT ck_solicitud_firma_tipo;
ALTER TABLE firma.solicitud_firma ADD CONSTRAINT ck_solicitud_firma_tipo
    CHECK (documento_tipo IN ('CONTRATO','DOCUMENTO_EMPLEADO','ACTA_REUNION','SANCION_COMUNICADO',
                              'COMUNICADO_MEDICO','AD_HOC'));
