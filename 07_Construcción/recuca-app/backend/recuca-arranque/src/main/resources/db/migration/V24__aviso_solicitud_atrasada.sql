-- ============================================================================
-- V24 · Alerta de solicitud VIGENTE atrasada (CU-013/CU-025 ampliados)
--
-- A pedido directo de Sofía: si el empleado no atiende una solicitud VIGENTE
-- (ni carga el documento, ni actualiza el dato) en 8 días calendario, se
-- emite una alerta — mismo mecanismo que compartido.aviso_vencimiento_emitido
-- ya usa para documentos/contratos/evaluaciones/actividades, aplicado aquí a
-- "cuánto lleva vigente sin atender" en vez de "cuánto falta para vencer".
-- ============================================================================

ALTER TABLE compartido.aviso_vencimiento_emitido DROP CONSTRAINT ck_aviso_entidad;
ALTER TABLE compartido.aviso_vencimiento_emitido ADD CONSTRAINT ck_aviso_entidad
    CHECK (entidad_tipo IN ('DOCUMENTO','CONTRATO','EVALUACION_MEDICA','ACTIVIDAD','SOLICITUD_HABILITACION'));
