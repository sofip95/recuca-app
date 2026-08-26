#!/bin/bash
# Batería de invariantes del esquema. Dos clases de comprobación:
#   t() y r()  = NEGATIVAS: la sentencia DEBE ser rechazada por la BD.
#   p(), pr() y m() = POSITIVAS: la sentencia DEBE ser aceptada.
# Las positivas no son decorado: una base que lo rechazara todo pasaría las
# negativas sin protestar, y solo los controles positivos delatan ese caso.
# En una prueba negativa no basta con que falle: tiene que fallar por lo que se
# está probando, así que cada PASS imprime la restricción que la rechazó.
# Parametrizable por entorno para poder correrla contra cualquier cluster.
DB=${RECUCA_DB:-recuca_v2}; PORT=${RECUCA_PORT:-5433}; HOST=${RECUCA_HOST:-/tmp}; ok=0; bad=0
t() {  # t "descripcion" "sql"
  msg=$(su postgres -c "psql -h $HOST -p $PORT -d $DB -q -v ON_ERROR_STOP=1 -c \"BEGIN; $2 ROLLBACK;\"" 2>&1)
  if [ $? -ne 0 ]; then
     printf 'PASS  %-62s | %s\n' "$1" "$(echo "$msg" | grep -m1 -oE '(violates [a-z ]+constraint \"[a-z_0-9]+\"|permission denied[^\"]*|conflicting key value[^\"]*)' | head -c 90)"
     ok=$((ok+1))
  else
     printf 'FALLO %-62s | LA BASE LO ACEPTÓ\n' "$1"; bad=$((bad+1))
  fi
}
p() {  # p "descripcion" "sql"  -> caso POSITIVO: debe ser aceptado
  su postgres -c "psql -h $HOST -p $PORT -d $DB -q -v ON_ERROR_STOP=1 -c \"BEGIN; $2 ROLLBACK;\"" >/dev/null 2>&1
  if [ $? -eq 0 ]; then printf 'PASS  %-62s | aceptado como se esperaba\n' "$1"; ok=$((ok+1));
  else printf 'FALLO %-62s | LA BASE LO RECHAZÓ\n' "$1"; bad=$((bad+1)); fi
}
echo "=============================================================================="
echo " BATERÍA DE PRUEBAS DE INVARIANTES — esquema físico Recuca v2.0"
echo "=============================================================================="

t "RN-01 cédula duplicada (citext, distinto casing)" \
"INSERT INTO empleados.empleado (identidad_tipo,identidad_numero,identidad_fecha_expedicion,nombres,apellidos,fecha_nacimiento,correo,celular,cargo_id,turno_elemento_id,salario_base,eps,arl,fondo_pension,caja_compensacion,grupo_sanguineo,contacto_emergencia_nombre,contacto_emergencia_telefono,parentesco,genero_elemento_id,etnia_elemento_id,discapacidad_elemento_id,estado_civil_elemento_id,tipo_vivienda_elemento_id,medio_transporte_elemento_id,nivel_escolaridad_elemento_id,ciudad_residencia,personas_a_cargo,es_cabeza_de_familia) SELECT identidad_tipo,identidad_numero,identidad_fecha_expedicion,nombres,apellidos,fecha_nacimiento,'otro@recuca.com',celular,cargo_id,turno_elemento_id,salario_base,eps,arl,fondo_pension,caja_compensacion,grupo_sanguineo,contacto_emergencia_nombre,contacto_emergencia_telefono,parentesco,genero_elemento_id,etnia_elemento_id,discapacidad_elemento_id,estado_civil_elemento_id,tipo_vivienda_elemento_id,medio_transporte_elemento_id,nivel_escolaridad_elemento_id,ciudad_residencia,personas_a_cargo,es_cabeza_de_familia FROM empleados.empleado WHERE id=1;"

t "INV-PER-01 segundo periodo laboral VIGENTE del mismo empleado" \
"INSERT INTO empleados.periodo_laboral (empleado_id,numero_vinculo,fecha_inicio,estado) VALUES (1,2,'2026-01-01','VIGENTE');"

p "INV-PER-01 segundo periodo CERRADO sí se permite" \
"UPDATE empleados.periodo_laboral SET estado='CERRADO', fecha_retiro='2025-12-31', motivo_retiro='RENUNCIA' WHERE id=1; INSERT INTO empleados.periodo_laboral (empleado_id,numero_vinculo,fecha_inicio,estado) VALUES (1,2,'2026-01-01','VIGENTE');"

t "INV-PER-05 periodo CERRADO sin fecha de retiro" \
"UPDATE empleados.periodo_laboral SET estado='CERRADO' WHERE id=1;"

t "INV-CON-02 contrato VIGENTE traslapado en el mismo periodo (EXCLUDE gist)" \
"INSERT INTO contratos.contrato (empleado_id,periodo_laboral_id,tipo,cargo_id,area_dependencia,fecha_inicio,tiene_vencimiento,fecha_terminacion,estado,pendiente_de_firma) VALUES (1,1,'TERMINO_FIJO_PRESENCIAL',1,'Producción','2024-06-01',true,'2025-06-30','VIGENTE',false);"

p "INV-CON-02 contrato VIGENTE posterior sin traslape sí se permite" \
"INSERT INTO contratos.contrato (empleado_id,periodo_laboral_id,tipo,cargo_id,area_dependencia,fecha_inicio,tiene_vencimiento,fecha_terminacion,estado,pendiente_de_firma) VALUES (1,1,'TERMINO_FIJO_PRESENCIAL',1,'Producción','2025-02-01',true,'2026-01-31','VIGENTE',false);"

t "INV-CON-03 contrato indefinido con fecha de terminación" \
"INSERT INTO contratos.contrato (empleado_id,periodo_laboral_id,tipo,cargo_id,area_dependencia,fecha_inicio,tiene_vencimiento,fecha_terminacion,estado,pendiente_de_firma) VALUES (1,1,'TERMINO_INDEFINIDO',1,'Producción','2026-03-01',true,'2027-03-01','VIGENTE',false);"

t "INV-CON-03 contrato a término fijo sin fecha de terminación" \
"INSERT INTO contratos.contrato (empleado_id,periodo_laboral_id,tipo,cargo_id,area_dependencia,fecha_inicio,tiene_vencimiento,fecha_terminacion,estado,pendiente_de_firma) VALUES (1,1,'TERMINO_FIJO_PRESENCIAL',1,'Producción','2026-03-01',false,NULL,'VIGENTE',false);"

t "DEC-032 novedad APROBADA sin días calculados" \
"INSERT INTO novedades.novedad_ausentismo (empleado_id,periodo_laboral_id,tipo,fecha_inicio,fecha_fin,remunerada,estado,origen) VALUES (1,1,'VACACIONES','2026-09-01','2026-09-10',true,'APROBADA','SOLICITUD_EMPLEADO');"

p "DEC-032 novedad PENDIENTE sin días sí se permite" \
"INSERT INTO novedades.novedad_ausentismo (empleado_id,periodo_laboral_id,tipo,fecha_inicio,fecha_fin,remunerada,estado,origen) VALUES (1,1,'VACACIONES','2026-09-01','2026-09-10',true,'PENDIENTE','SOLICITUD_EMPLEADO');"

t "INV-DOC-02 documento vencible sin fecha de vencimiento" \
"INSERT INTO documental.documento_empleado (empleado_id,periodo_laboral_id,tipo_documento_id,nombre,tiene_vencimiento,fecha_vencimiento,estado) VALUES (1,1,(SELECT id FROM documental.tipo_documento LIMIT 1),'Certificado',true,NULL,'VIGENTE');"

t "RF-USR-16 cuenta de respaldo asociada a un empleado" \
"INSERT INTO seguridad.cuenta_acceso (empleado_id,identificador_acceso,contrasena_hash,rol,tipo_cuenta,estado,cambio_obligatorio_pendiente,intentos_fallidos) VALUES (1,'respaldo@recuca.com','\$2a\$12\$abcdefghijklmnopqrstuv','ADMINISTRADOR','RESPALDO','HABILITADA',false,0);"

p "RF-USR-16 cuenta de respaldo SIN empleado sí se permite" \
"INSERT INTO seguridad.cuenta_acceso (empleado_id,identificador_acceso,contrasena_hash,rol,tipo_cuenta,estado,cambio_obligatorio_pendiente,intentos_fallidos) VALUES (NULL,'respaldo@recuca.com','\$2a\$12\$abcdefghijklmnopqrstuv','ADMINISTRADOR','RESPALDO','HABILITADA',false,0);"

t "RF-USR-16 cuenta PRINCIPAL sin empleado asociado" \
"INSERT INTO seguridad.cuenta_acceso (empleado_id,identificador_acceso,contrasena_hash,rol,tipo_cuenta,estado,cambio_obligatorio_pendiente,intentos_fallidos) VALUES (NULL,'suelta@recuca.com','\$2a\$12\$abcdefghijklmnopqrstuv','EMPLEADO','PRINCIPAL','HABILITADA',false,0);"

t "RN-06 segunda cuenta ADMINISTRADOR PRINCIPAL (ya existe una en la semilla)" \
"INSERT INTO seguridad.cuenta_acceso (empleado_id,identificador_acceso,contrasena_hash,rol,tipo_cuenta,estado,cambio_obligatorio_pendiente,intentos_fallidos) SELECT id,'jorge.restrepo@recuca.com','\$2a\$12\$abcdefghijklmnopqrstuv','ADMINISTRADOR','PRINCIPAL','HABILITADA',false,0 FROM empleados.empleado WHERE identidad_numero='1094599999';"

p "RN-06 una segunda cuenta ADMINISTRADOR de RESPALDO sí se permite" \
"INSERT INTO seguridad.cuenta_acceso (empleado_id,identificador_acceso,contrasena_hash,rol,tipo_cuenta,estado,cambio_obligatorio_pendiente,intentos_fallidos) VALUES (NULL,'gerencia.respaldo@recuca.com','\$2a\$12\$abcdefghijklmnopqrstuv','ADMINISTRADOR','RESPALDO','HABILITADA',false,0);"

t "INV-PLA-02 dos versiones vigentes de la misma plantilla" \
"INSERT INTO contratos.version_plantilla (plantilla_contrato_id,numero,archivo_ruta,archivo_nombre_original,archivo_formato,archivo_tamano_bytes,archivo_hash,vigente) VALUES (1,2,'s3://x/v2.docx','f.docx','DOCX',1024,repeat('b',64),true);"

t "ABIERTO-29 celda con dos valores tipados simultáneos" \
"INSERT INTO matrices.fila_matriz (definicion_matriz_id,estado) VALUES ((SELECT id FROM matrices.definicion_matriz LIMIT 1),'VISIBLE'); INSERT INTO matrices.valor_celda (fila_matriz_id,columna_matriz_id,valor_texto,valor_numero) VALUES (currval(pg_get_serial_sequence('matrices.fila_matriz','id')),(SELECT id FROM matrices.columna_matriz LIMIT 1),'texto',5);"

t "INV-EMP-03 correo con formato inválido" \
"UPDATE empleados.empleado SET correo='sin-arroba' WHERE id=1;"

t "Coherencia documental: expedición anterior al nacimiento" \
"UPDATE empleados.empleado SET identidad_fecha_expedicion='1990-01-01' WHERE id=1;"

t "Anexo H: acción de auditoría fuera del catálogo (minúsculas)" \
"INSERT INTO compartido.registro_auditoria (ocurrido_en,accion,entidad_tipo,entidad_id,rol_actor,con_cuenta_respaldo,resultado) VALUES (now(),'empleado_creado','empleado',1,'ADMINISTRADOR',false,'EXITOSO');"

echo "------------------------------------------------------------------------------"
echo " PRIVILEGIOS DEL ROL DE APLICACIÓN (RN-19)"
echo "------------------------------------------------------------------------------"
r() {
  msg=$(su postgres -c "psql -h $HOST -p $PORT -d $DB -q -v ON_ERROR_STOP=1 -c \"BEGIN; SET LOCAL ROLE recuca_app; $2 ROLLBACK;\"" 2>&1)
  if [ $? -ne 0 ]; then printf 'PASS  %-62s | %s\n' "$1" "$(echo "$msg"|grep -m1 -oE 'permission denied.*'|head -c 60)"; ok=$((ok+1));
  else printf 'FALLO %-62s | LA BASE LO ACEPTÓ\n' "$1"; bad=$((bad+1)); fi
}
r "recuca_app NO puede borrar empleados"            "DELETE FROM empleados.empleado WHERE id=1;"
r "recuca_app NO puede borrar el registro de auditoría" "DELETE FROM compartido.registro_auditoria WHERE true;"
r "recuca_app NO puede modificar el registro de auditoría" "UPDATE compartido.registro_auditoria SET accion='X' WHERE true;"
r "recuca_app NO puede borrar contratos"            "DELETE FROM contratos.contrato WHERE id=1;"
r "recuca_app NO puede borrar documentos"           "DELETE FROM documental.documento_empleado WHERE true;"
r "recuca_app NO puede crear tablas"                "CREATE TABLE empleados.x(i int);"

pr() {
  su postgres -c "psql -h $HOST -p $PORT -d $DB -q -v ON_ERROR_STOP=1 -c \"BEGIN; SET LOCAL ROLE recuca_app; $2 ROLLBACK;\"" >/dev/null 2>&1
  if [ $? -eq 0 ]; then printf 'PASS  %-62s | permitido como se esperaba\n' "$1"; ok=$((ok+1));
  else printf 'FALLO %-62s | DENEGADO\n' "$1"; bad=$((bad+1)); fi
}
pr "recuca_app SÍ puede borrar sesiones (excepción 1)"       "DELETE FROM seguridad.sesion WHERE true;"
pr "recuca_app SÍ puede borrar contraseñas anteriores (exc. 2)" "DELETE FROM seguridad.contrasena_anterior WHERE true;"
pr "recuca_app SÍ puede borrar avisos emitidos (excepción 3)"   "DELETE FROM compartido.aviso_vencimiento_emitido WHERE true;"
pr "recuca_app SÍ puede insertar en auditoría"                  "INSERT INTO compartido.registro_auditoria (ocurrido_en,accion,entidad_tipo,entidad_id,rol_actor,con_cuenta_respaldo,resultado) VALUES (now(),'EMPLEADO_REGISTRADO','empleado',1,'ADMINISTRADOR',false,'EXITOSO');"

r "recuca_app NO puede modificar la PARTICIÓN 2026 directamente" "UPDATE compartido.registro_auditoria_2026 SET accion='X' WHERE true;"
r "recuca_app NO puede borrar la PARTICIÓN 2026 directamente"    "DELETE FROM compartido.registro_auditoria_2026 WHERE true;"
m() {
  su postgres -c "psql -h $HOST -p $PORT -d $DB -q -v ON_ERROR_STOP=1 -c \"BEGIN; SET LOCAL ROLE recuca_migracion; $2 ROLLBACK;\"" >/dev/null 2>&1
  if [ $? -eq 0 ]; then printf 'PASS  %-62s | permitido como se esperaba\n' "$1"; ok=$((ok+1));
  else printf 'FALLO %-62s | DENEGADO\n' "$1"; bad=$((bad+1)); fi
}
m "recuca_migracion SÍ puede crear la partición 2028 por la función" "SELECT compartido.crear_particion_auditoria(2028);"
t "recuca_app NO puede ejecutar crear_particion_auditoria" "SET LOCAL ROLE recuca_app; SELECT compartido.crear_particion_auditoria(2029);"

echo "=============================================================================="
printf " RESULTADO: %d correctas, %d fallidas\n" $ok $bad
echo "=============================================================================="
exit $bad
