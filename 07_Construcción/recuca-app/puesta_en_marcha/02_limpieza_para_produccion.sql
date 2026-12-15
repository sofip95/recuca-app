\set ON_ERROR_STOP 1
BEGIN;
-- Las protecciones de solo inserción (triggers de usuario) se apagan SOLO en esta copia.
DO $$ DECLARE r record; BEGIN
  FOR r IN SELECT c.oid::regclass AS t FROM pg_class c JOIN pg_namespace n ON n.oid=c.relnamespace
           WHERE c.relkind IN ('r','p') AND n.nspname NOT IN ('pg_catalog','information_schema','public','flyway')
  LOOP EXECUTE format('ALTER TABLE %s DISABLE TRIGGER USER', r.t); END LOOP; END $$;

CREATE TEMP TABLE emp AS SELECT id FROM empleados.empleado WHERE id IN (3,4,47,48);
CREATE TEMP TABLE cta AS SELECT id FROM seguridad.cuenta_acceso WHERE empleado_id IN (SELECT id FROM emp);
CREATE TEMP TABLE per AS SELECT id FROM empleados.periodo_laboral WHERE empleado_id IN (SELECT id FROM emp);

-- 1. Capacitaciones e inducciones: todo
TRUNCATE capacitaciones.respuesta_quiz, capacitaciones.opcion_pregunta, capacitaciones.pregunta_quiz,
         capacitaciones.respuesta_induccion, capacitaciones.resultado_induccion, capacitaciones.aviso_induccion,
         capacitaciones.cuestionario, capacitaciones.asistencia_actividad, capacitaciones.convocatoria_sesion,
         capacitaciones.codigo_qr_anterior, capacitaciones.evidencia_sesion, capacitaciones.sesion_actividad,
         capacitaciones.destinatario_actividad, capacitaciones.actividad_area, capacitaciones.actividad_cargo,
         capacitaciones.actividad, capacitaciones.induccion,
         capacitaciones.participante_capacitacion_externa, capacitaciones.capacitacion_externa;
-- 2. Firmas: todas
TRUNCATE firma.firmante, firma.solicitud_firma;
-- 3. Bandeja de notificaciones (avisos del periodo de pruebas) y sesiones abiertas
TRUNCATE notificaciones.notificacion, seguridad.sesion, seguridad.token_recuperacion;

-- 4. Todo lo de los empleados de prueba
DELETE FROM asistencia.mapeo_identidad WHERE empleado_id IN (SELECT id FROM emp);
-- Los eventos del dispositivo que se incorporaron como marcaciones de los empleados de prueba
-- se borran con ellas (si quedaran pendientes, se volverían a incorporar).
DELETE FROM asistencia.evento_acceso_no_resuelto WHERE marcacion_id IN (SELECT id FROM asistencia.marcacion WHERE empleado_id IN (SELECT id FROM emp));
DELETE FROM asistencia.marcacion WHERE empleado_id IN (SELECT id FROM emp);
DELETE FROM contratos.documento_contrato WHERE contrato_id IN (SELECT id FROM contratos.contrato WHERE empleado_id IN (SELECT id FROM emp));
UPDATE contratos.contrato SET contrato_anterior_id=NULL WHERE contrato_anterior_id IN (SELECT id FROM contratos.contrato WHERE empleado_id IN (SELECT id FROM emp));
DELETE FROM compartido.aviso_vencimiento_emitido WHERE (entidad_tipo ILIKE '%contrato%' AND entidad_id IN (SELECT id FROM contratos.contrato WHERE empleado_id IN (SELECT id FROM emp)))
   OR (entidad_tipo ILIKE '%documento%' AND entidad_id IN (SELECT id FROM documental.documento_empleado WHERE empleado_id IN (SELECT id FROM emp)));
DELETE FROM contratos.contrato WHERE empleado_id IN (SELECT id FROM emp);
DELETE FROM documental.version_documento WHERE documento_empleado_id IN (SELECT id FROM documental.documento_empleado WHERE empleado_id IN (SELECT id FROM emp));
DELETE FROM documental.documento_empleado WHERE empleado_id IN (SELECT id FROM emp);
DELETE FROM empleados.solicitud_campo WHERE solicitud_habilitacion_id IN (SELECT id FROM empleados.solicitud_habilitacion WHERE empleado_id IN (SELECT id FROM emp));
DELETE FROM empleados.solicitud_habilitacion WHERE empleado_id IN (SELECT id FROM emp);
DELETE FROM novedades.soporte_novedad WHERE novedad_ausentismo_id IN (SELECT id FROM novedades.novedad_ausentismo WHERE empleado_id IN (SELECT id FROM emp));
DELETE FROM novedades.novedad_ausentismo WHERE empleado_id IN (SELECT id FROM emp);
DELETE FROM novedades.saldo_vacaciones WHERE empleado_id IN (SELECT id FROM emp);
DELETE FROM seguridad_social.cobertura_planilla WHERE empleado_id IN (SELECT id FROM emp);
DELETE FROM sst.comentario_reunion WHERE empleado_id IN (SELECT id FROM emp);
DELETE FROM sst.participante_reunion WHERE empleado_id IN (SELECT id FROM emp);
DELETE FROM sst.destinatario_sancion WHERE empleado_id IN (SELECT id FROM emp);
DELETE FROM sst.evaluacion_medica WHERE empleado_id IN (SELECT id FROM emp);
DELETE FROM sst.registro_salud WHERE empleado_id IN (SELECT id FROM emp);
DELETE FROM sst.investigacion_evento WHERE empleado_id IN (SELECT id FROM emp);
-- 5. Los 153 asientos de la bitácora ligados a ellos o a sus cuentas
DELETE FROM compartido.registro_auditoria WHERE empleado_id IN (SELECT id FROM emp) OR cuenta_acceso_id IN (SELECT id FROM cta) OR periodo_laboral_id IN (SELECT id FROM per);

-- 5b. Otros restos de pruebas (decisión de Sofía, 15 dic)
DELETE FROM contratos.campo_variable_plantilla;
DELETE FROM contratos.version_plantilla;
DELETE FROM contratos.plantilla_contrato;
DELETE FROM compartido.aviso_vencimiento_emitido WHERE entidad_tipo ILIKE '%documento%' AND entidad_id IN (2,3);
DELETE FROM documental.version_documento WHERE documento_empleado_id IN (2,3);
DELETE FROM documental.documento_empleado WHERE id IN (2,3);
TRUNCATE biblioteca.version_archivo, biblioteca.archivo_biblioteca, biblioteca.carpeta_biblioteca, biblioteca.biblioteca_documental;
-- 6. Cuentas, vínculos y empleados
DELETE FROM seguridad.contrasena_anterior WHERE cuenta_acceso_id IN (SELECT id FROM cta);
DELETE FROM seguridad.cuenta_acceso WHERE id IN (SELECT id FROM cta);
DELETE FROM empleados.periodo_laboral WHERE id IN (SELECT id FROM per);
DELETE FROM empleados.empleado WHERE id IN (SELECT id FROM emp);

DO $$ DECLARE r record; BEGIN
  FOR r IN SELECT c.oid::regclass AS t FROM pg_class c JOIN pg_namespace n ON n.oid=c.relnamespace
           WHERE c.relkind IN ('r','p') AND n.nspname NOT IN ('pg_catalog','information_schema','public','flyway')
  LOOP EXECUTE format('ALTER TABLE %s ENABLE TRIGGER USER', r.t); END LOOP; END $$;
COMMIT;
