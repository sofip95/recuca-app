-- ============================================================================
-- V13 · DELETE de recuca_app sobre las tablas de colección de tipo_documento
-- Recuca — SG de SST y RRHH · esquema físico v2.0 · PostgreSQL 18 (DEC-041)
-- ============================================================================

-- RN-19/criterio C6 (V12): el rol de aplicación no recibe DELETE en ningún
-- esquema de negocio, salvo excepciones nominales y documentadas. Esta es la
-- cuarta: documental.tipo_documento_formato y documental.tipo_documento_cargo
-- (V4) son tablas de COLECCIÓN pura — la configuración VIGENTE de un tipo de
-- documento (qué formatos admite, qué cargos lo exigen), sin fila propia ni
-- historia que conservar — no registros de negocio que RN-19 proteja. CU-020
-- FA-02 permite editar esa configuración (quitar un formato, quitar un cargo),
-- y sin DELETE aquí, Hibernate no puede sincronizar la colección: falla igual
-- que documentó SolicitudAdaptador para solicitud_campo, con la diferencia de
-- que esa sí es un registro histórico inmutable (DEC-132) y esta no lo es.
--
-- Comparar con empleados.solicitud_campo, que se queda SIN DELETE a propósito:
-- el alcance de una solicitud ya creada es fijo (DEC-098, DEC-132) y GENERAR
-- una guardia en el adaptador es la protección correcta. tipo_documento_formato
-- y tipo_documento_cargo no tienen ese invariante: no hay ningún caso de uso
-- que dependa de que su contenido pasado sea reconstruible.
GRANT DELETE ON documental.tipo_documento_formato TO recuca_app;
GRANT DELETE ON documental.tipo_documento_cargo    TO recuca_app;
