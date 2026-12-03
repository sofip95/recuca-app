-- ============================================================================
-- V20 · «Otro» en CU-021: un documento de empleado sin tipo del catálogo
-- Recuca — SG de SST y RRHH · esquema físico v2.0 · PostgreSQL 18 (DEC-041)
-- ============================================================================

-- Hasta ahora tipo_documento_id era obligatorio: todo documento cargado tenía
-- que encajar en el catálogo administrable de documental.tipo_documento. A
-- pedido directo del producto, el administrador necesita cargar un documento
-- suelto —uno que no vale la pena meter al catálogo— con solo un nombre libre
-- (documento_empleado.nombre, que ya existía y ya era obligatorio).
--
-- uq_documento_tipo_vigente (periodo_laboral_id, tipo_documento_id) no
-- necesita cambiar: Postgres trata cada NULL de un índice único como distinto
-- de cualquier otro, así que dos documentos «Otro» del mismo periodo nunca
-- chocan entre sí — cada carga «Otro» nace como documento nuevo, nunca como
-- una versión de uno existente (no hay tipo con el cual encontrar «el vigente
-- de ese tipo»).
ALTER TABLE documental.documento_empleado ALTER COLUMN tipo_documento_id DROP NOT NULL;

COMMENT ON COLUMN documental.documento_empleado.tipo_documento_id IS 'Tipo del catálogo administrable. Nulo cuando el documento es "Otro": una carga con nombre libre, sin tipo de documental.tipo_documento ni las reglas de obligatoriedad/formato que ese catálogo trae.';
