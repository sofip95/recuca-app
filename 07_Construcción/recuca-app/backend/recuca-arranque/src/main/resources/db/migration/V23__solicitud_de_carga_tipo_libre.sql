-- ============================================================================
-- V23 · CU-022/CU-024: solicitar la carga de un documento «Otro»
--
-- A pedido directo de Sofía: hasta ahora toda solicitud de tipo
-- CARGA_DE_DOCUMENTO exigía un tipo_documento_id del catálogo administrable
-- (ck_solicitud_documento). V20 ya había permitido una carga directa (CU-021)
-- sin tipo del catálogo, con solo un nombre libre; esta migración extiende el
-- mismo criterio a la SOLICITUD: quien la crea (administrador o empleado)
-- puede pedir «Otro» con un nombre libre en vez de un tipo del catálogo.
--
-- nombre_documento es quien nombra el documento «Otro» pedido —no quien lo
-- carga: CU-023 no diligencia nombre ni vencimiento (RF-DOC-03)—, así que el
-- nombre tiene que fijarse aquí, en la solicitud, para que CargarDocumentoSolicitado
-- tenga de dónde tomarlo cuando no hay tipo_documento_id.
-- ============================================================================

ALTER TABLE empleados.solicitud_habilitacion ALTER COLUMN tipo_documento_id DROP NOT NULL;
ALTER TABLE empleados.solicitud_habilitacion ADD COLUMN nombre_documento varchar(255);

ALTER TABLE empleados.solicitud_habilitacion DROP CONSTRAINT ck_solicitud_documento;
ALTER TABLE empleados.solicitud_habilitacion ADD CONSTRAINT ck_solicitud_documento
    CHECK ((tipo = 'CARGA_DE_DOCUMENTO') = (tipo_documento_id IS NOT NULL OR nombre_documento IS NOT NULL));

-- Exactamente uno de los dos, nunca ambos: «Otro» no tiene tipo del catálogo,
-- y un tipo del catálogo no necesita nombre libre (lo nombra el catálogo).
ALTER TABLE empleados.solicitud_habilitacion ADD CONSTRAINT ck_solicitud_documento_exclusivo
    CHECK (tipo_documento_id IS NULL OR nombre_documento IS NULL);

COMMENT ON COLUMN empleados.solicitud_habilitacion.tipo_documento_id IS 'Único tipo del catálogo que la solicitud habilita, cuando es de carga y no es «Otro». Clave foránea hacia el contexto documental: es la única dependencia inversa del modelo y se admite por ser una referencia de solo lectura a un catálogo. Una petición que cargue otro tipo se rechaza en el servidor (CU-023 FE-03). Nulo cuando nombre_documento no lo es (CU-022/CU-024 «Otro», V23).';
COMMENT ON COLUMN empleados.solicitud_habilitacion.nombre_documento IS 'Nombre libre del documento «Otro» que la solicitud pide, cuando no tiene tipo del catálogo (CU-022/CU-024 «Otro», V23, mismo criterio que documento_empleado.nombre para la carga directa, V20). Nulo cuando tipo_documento_id no lo es.';
