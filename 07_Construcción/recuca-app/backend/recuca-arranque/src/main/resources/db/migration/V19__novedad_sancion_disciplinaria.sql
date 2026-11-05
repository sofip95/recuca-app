-- ============================================================================
-- V19 · M05 Novedades: nuevo tipo SANCION_DISCIPLINARIA
--
-- A pedido directo de Sofía: una suspensión disciplinaria es un tipo de
-- ausentismo distinto de PERMISO o AUSENCIA_INJUSTIFICADA, y antes no tenía
-- dónde registrarse sin forzarla dentro de uno de los dos. Aditiva: no toca
-- ninguna fila existente, solo amplía la lista de valores aceptados.
-- ============================================================================

ALTER TABLE novedades.novedad_ausentismo DROP CONSTRAINT ck_novedad_tipo;

ALTER TABLE novedades.novedad_ausentismo ADD CONSTRAINT ck_novedad_tipo CHECK (tipo IN (
    'VACACIONES','PERMISO','LICENCIA_DE_MATERNIDAD','LICENCIA_DE_PATERNIDAD','LICENCIA_DE_LUTO',
    'LICENCIA_DE_CALAMIDAD_DOMESTICA','INCAPACIDAD_DE_ORIGEN_COMUN','AUSENCIA_INJUSTIFICADA',
    'EVENTO_CAPACITACION','ACCIDENTE_DE_TRABAJO','ENFERMEDAD_LABORAL','SANCION_DISCIPLINARIA'));
