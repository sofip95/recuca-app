-- Semilla mínima para las pruebas de invariantes. NO forma parte del esquema.
INSERT INTO empleados.cargo (nombre, area_dependencia, estado) VALUES ('Operario de producción','Producción','ACTIVO');
INSERT INTO empleados.elemento_catalogo (catalogo_parametrico_id, nombre, orden, es_valor_oficial)
SELECT id,'Turno diurno',1,false FROM empleados.catalogo_parametrico WHERE codigo='TURNO';

INSERT INTO empleados.empleado (
  identidad_tipo, identidad_numero, identidad_fecha_expedicion, nombres, apellidos,
  fecha_nacimiento, correo, celular, cargo_id, turno_elemento_id, salario_base,
  eps, arl, fondo_pension, caja_compensacion, grupo_sanguineo,
  contacto_emergencia_nombre, contacto_emergencia_telefono, parentesco,
  genero_elemento_id, etnia_elemento_id, discapacidad_elemento_id, estado_civil_elemento_id,
  tipo_vivienda_elemento_id, medio_transporte_elemento_id, nivel_escolaridad_elemento_id,
  ciudad_residencia, personas_a_cargo, es_cabeza_de_familia)
SELECT 'CC','1094512345','2015-03-10','Ana María','Gómez Rojas','1997-01-05',
       'ana.gomez@recuca.com','3001112233', c.id, t.id, 1800000,
       'Sura','Sura','Porvenir','Comfenalco','O+','Luis Gómez','3004445566','Padre',
       g.id, e.id, d.id, ec.id, tv.id, mt.id, ne.id,'Medellín',0,false
FROM empleados.cargo c,
     (SELECT e.id FROM empleados.elemento_catalogo e JOIN empleados.catalogo_parametrico p ON p.id=e.catalogo_parametrico_id WHERE p.codigo='TURNO' LIMIT 1) t,
     (SELECT e.id FROM empleados.elemento_catalogo e JOIN empleados.catalogo_parametrico p ON p.id=e.catalogo_parametrico_id WHERE p.codigo='GENERO' LIMIT 1) g,
     (SELECT e.id FROM empleados.elemento_catalogo e JOIN empleados.catalogo_parametrico p ON p.id=e.catalogo_parametrico_id WHERE p.codigo='ETNIA' LIMIT 1) e,
     (SELECT e.id FROM empleados.elemento_catalogo e JOIN empleados.catalogo_parametrico p ON p.id=e.catalogo_parametrico_id WHERE p.codigo='DISCAPACIDAD' LIMIT 1) d,
     (SELECT e.id FROM empleados.elemento_catalogo e JOIN empleados.catalogo_parametrico p ON p.id=e.catalogo_parametrico_id WHERE p.codigo='ESTADO_CIVIL' LIMIT 1) ec,
     (SELECT e.id FROM empleados.elemento_catalogo e JOIN empleados.catalogo_parametrico p ON p.id=e.catalogo_parametrico_id WHERE p.codigo='TIPO_VIVIENDA' LIMIT 1) tv,
     (SELECT e.id FROM empleados.elemento_catalogo e JOIN empleados.catalogo_parametrico p ON p.id=e.catalogo_parametrico_id WHERE p.codigo='MEDIO_TRANSPORTE' LIMIT 1) mt,
     (SELECT e.id FROM empleados.elemento_catalogo e JOIN empleados.catalogo_parametrico p ON p.id=e.catalogo_parametrico_id WHERE p.codigo='NIVEL_ESCOLARIDAD' LIMIT 1) ne;

INSERT INTO empleados.periodo_laboral (empleado_id, numero_vinculo, fecha_inicio, estado)
SELECT id,1,'2024-02-01','VIGENTE' FROM empleados.empleado;

INSERT INTO contratos.contrato (empleado_id, periodo_laboral_id, tipo, cargo_id, area_dependencia,
  fecha_inicio, tiene_vencimiento, fecha_terminacion, estado, pendiente_de_firma)
SELECT p.empleado_id, p.id, 'TERMINO_FIJO_PRESENCIAL', e.cargo_id, 'Producción',
       '2024-02-01', true, '2025-01-31', 'VIGENTE', false
FROM empleados.periodo_laboral p JOIN empleados.empleado e ON e.id=p.empleado_id;

INSERT INTO contratos.plantilla_contrato (nombre, tipo_contrato_aplicable, estado)
VALUES ('Plantilla término fijo','TERMINO_FIJO_PRESENCIAL','ACTIVO');
INSERT INTO contratos.version_plantilla (plantilla_contrato_id, numero, archivo_ruta,
  archivo_nombre_original, archivo_formato, archivo_tamano_bytes, archivo_hash, vigente)
SELECT id,1,'s3://recuca/plantillas/1/v1.docx','fijo.docx','DOCX',20480, repeat('a',64), true
FROM contratos.plantilla_contrato;

-- Segundo empleado y cuenta administradora principal. Existen para que la prueba
-- de RN-06 (una sola cuenta ADMINISTRADOR PRINCIPAL) llegue de verdad al índice
-- uq_cuenta_admin_principal. Sin ellos, el intento chocaba antes con
-- ck_cuenta_respaldo y la prueba pasaba por la razón equivocada.
INSERT INTO empleados.empleado (
  identidad_tipo, identidad_numero, identidad_fecha_expedicion, nombres, apellidos,
  fecha_nacimiento, correo, celular, cargo_id, turno_elemento_id, salario_base,
  eps, arl, fondo_pension, caja_compensacion, grupo_sanguineo,
  contacto_emergencia_nombre, contacto_emergencia_telefono, parentesco,
  genero_elemento_id, etnia_elemento_id, discapacidad_elemento_id, estado_civil_elemento_id,
  tipo_vivienda_elemento_id, medio_transporte_elemento_id, nivel_escolaridad_elemento_id,
  ciudad_residencia, personas_a_cargo, es_cabeza_de_familia)
SELECT 'CC','1094599999','2012-08-20','Jorge Iván','Restrepo Ossa','1990-06-14',
       'jorge.restrepo@recuca.com','3009998877', cargo_id, turno_elemento_id, 2600000,
       eps, arl, fondo_pension, caja_compensacion, 'A+','Marta Ossa','3007776655','Madre',
       genero_elemento_id, etnia_elemento_id, discapacidad_elemento_id, estado_civil_elemento_id,
       tipo_vivienda_elemento_id, medio_transporte_elemento_id, nivel_escolaridad_elemento_id,
       'Medellín',2,true
FROM empleados.empleado WHERE identidad_numero='1094512345';

INSERT INTO empleados.periodo_laboral (empleado_id, numero_vinculo, fecha_inicio, estado)
SELECT id,1,'2023-05-02','VIGENTE' FROM empleados.empleado WHERE identidad_numero='1094599999';

INSERT INTO seguridad.cuenta_acceso (empleado_id, identificador_acceso, contrasena_hash,
  rol, tipo_cuenta, estado, cambio_obligatorio_pendiente, intentos_fallidos)
SELECT id,'ana.gomez@recuca.com','$2a$12$abcdefghijklmnopqrstuv','ADMINISTRADOR','PRINCIPAL','HABILITADA',false,0
FROM empleados.empleado WHERE identidad_numero='1094512345';
