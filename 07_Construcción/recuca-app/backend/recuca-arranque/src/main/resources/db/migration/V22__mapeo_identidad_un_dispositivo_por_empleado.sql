-- ============================================================================
-- V22 · M07 CU-058: un solo dispositivo activo por empleado
--
-- A pedido directo de Sofía: el dominio permitía más de un mapeo ACTIVO por
-- empleado (DEC-184). Se revierte esa decisión — un empleado tiene un solo
-- dispositivo —, y se añade el espejo exacto de uq_mapeo_identificador_activo
-- (INV-MAP-01) para que la base de datos, no solo la aplicación, impida dos
-- filas ACTIVO del mismo empleado.
-- ============================================================================

CREATE UNIQUE INDEX uq_mapeo_empleado_activo ON asistencia.mapeo_identidad (empleado_id) WHERE estado = 'ACTIVO';
COMMENT ON INDEX asistencia.uq_mapeo_empleado_activo IS 'INV-MAP-02. Parcial, para permitir la reasignación conservando el histórico.';
