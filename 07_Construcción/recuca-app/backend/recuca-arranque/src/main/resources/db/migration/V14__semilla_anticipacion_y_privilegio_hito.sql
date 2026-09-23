-- ============================================================================
-- V14 · Semilla de la configuración de anticipación y privilegio de M14
-- Recuca — SG de SST y RRHH · esquema físico v2.0 · PostgreSQL 18 (DEC-041)
-- Migración generada desde el esquema verificado; NO editar una migración ya
-- aplicada: los cambios van en una migración nueva (Flyway calcula la suma de
-- verificación de cada archivo y falla si un archivo aplicado cambia).
-- ============================================================================

-- CU-121 · un mes, quince días y ocho días antes del vencimiento (RF-NOT-07),
-- los mismos que ya aplicaban codificados en HitosDeAnticipacion.ESTANDAR
-- (recuca-compartido) mientras M14 no existía. Sembrarlos aquí es lo que hace
-- que ConfiguracionDeAnticipacionJdbc.vigentes() encuentre siempre al menos
-- una fila desde el primer arranque, sin depender de su propio último recurso
-- (INV-CFG-01: la configuración nunca queda vacía).
INSERT INTO notificaciones.configuracion_anticipacion (id) VALUES (1)
ON CONFLICT (id) DO NOTHING;

INSERT INTO notificaciones.hito_anticipacion (configuracion_id, cantidad, unidad) VALUES
    (1, 1,  'MESES'),
    (1, 15, 'DIAS_CALENDARIO'),
    (1, 8,  'DIAS_CALENDARIO')
ON CONFLICT (cantidad, unidad) DO NOTHING;

-- RN-19/criterio C6 (V12): el rol de aplicación no recibe DELETE en ningún
-- esquema de negocio, salvo excepciones nominales y documentadas. Esta es la
-- quinta (después de contrasena_anterior, aviso_vencimiento_emitido, sesion y
-- las dos de V13): notificaciones.hito_anticipacion es, igual que
-- documental.tipo_documento_formato y tipo_documento_cargo, una tabla de
-- COLECCIÓN pura — el conjunto vigente de hitos, sin fila propia ni historia
-- que RN-19 proteja —, y CU-121 sustituye la configuración completa
-- (ConfigurarAnticipacionDeAlertas.actualizar borra e inserta, no actualiza
-- fila por fila: un hito quitado por el administrador deja de existir, no
-- queda «desactivado»).
GRANT DELETE ON notificaciones.hito_anticipacion TO recuca_app;
