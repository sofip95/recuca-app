-- ============================================================================
-- PUESTA EN MARCHA · paso 1 de 2 — semilla del administrador (DEC-078)
-- ============================================================================
-- NO es una migración de Flyway y NO debe moverse a db/migration: se ejecuta una
-- sola vez, a mano, en la instalación inicial, y jamás en un sistema ya en marcha.
--
-- POR QUÉ EXISTE.
--   CU-133 aprovisiona la primera cuenta administradora y necesita el empleado que
--   ejercerá esas funciones. Crear ese empleado es CU-007, cuya precondición es
--   «el administrador tiene sesión activa». Y antes hacen falta un cargo (CU-131)
--   y un turno (CU-132), con la misma precondición. Los cuatro se necesitan
--   mutuamente. Este guion rompe el ciclo por fuera de la aplicación, que es la
--   única forma de hacerlo sin abrir una vía sin autenticar (DEC-078, opción C).
--
-- QUIÉN LO EJECUTA.
--   El rol recuca_migracion, el mismo que aplica las migraciones. NUNCA recuca_app:
--   el rol de la aplicación no tiene —ni debe tener— privilegio para esto.
--     psql -U recuca_migracion -d recuca -f 01_semilla_administrador.sql
--
-- QUÉ NO SE SALTA.
--   Las reglas de negocio. Viven en la base (DEC-050): uq_empleado_identidad,
--   ck_empleado_correo_formato, ck_empleado_expedicion, las claves foráneas al
--   cargo y al turno y todas las demás se aplican igual a quien inserte. Lo que
--   este camino se salta son las validaciones de formulario y el flujo del caso
--   de uso, no las invariantes.
--
-- DESPUÉS DE ESTE GUION.
--   1. Invocar CU-133 (POST /api/seguridad/aprovisionamiento) con el id que
--      imprime la última consulta, y con el servicio FUERA de la red pública.
--
--   NOTA SOBRE UNA SEGUNDA EJECUCIÓN. El guion es de un solo uso, pero conviene
--   saber qué lo detiene exactamente: como el primer INSERT es el del cargo, en
--   una segunda ejecución con los mismos valores quien lo rechaza es
--   uq_cargo_nombre. Si se cambia el nombre del cargo pero se repite la cédula,
--   lo rechaza uq_empleado_identidad; si se cambia la cédula pero no el correo,
--   uq_empleado_correo. En los tres casos la transacción entera se revierte.
--   2. Iniciar sesión y revisar por CU-008 y CU-131 los tres registros creados
--      aquí, para que no queden con los valores de arranque.
--   3. Cargar los cargos y turnos reales de Recuca por CU-131 y CU-132.
-- ============================================================================

-- Sin esto, psql CONTINÚA tras un error: los INSERT siguientes fallarían con
-- «current transaction is aborted», el COMMIT se convertiría en ROLLBACK y la
-- última consulta devolvería cero filas. La integridad estaría a salvo —es todo
-- o nada— pero el operador vería una pantalla de errores sin ninguna señal clara
-- de qué pasó, y podría pasar a CU-133 creyendo que este paso fue bien.
\set ON_ERROR_STOP on

-- ---------------------------------------------------------------------------
-- SUSTITUYA ESTOS VALORES ANTES DE EJECUTAR. Son los del responsable de RRHH
-- y SST, no un ejemplo: quedan en la ficha de una persona real.
--
-- ATENCIÓN AL CORREO. Es el único de estos valores que NO se puede corregir
-- después: en cuanto el administrador inicie sesión por primera vez, el correo
-- queda fijado como su identidad de acceso y se vuelve inmutable (DEC-017,
-- INV-CTA-05). Los demás campos se corrigen por CU-008.
--
-- Y ATENCIÓN A LOS CAMPOS SOCIODEMOGRÁFICOS. Este guion los rellena con el
-- primer valor de cada catálogo porque las columnas son NOT NULL, de modo que
-- el responsable de RRHH queda registrado con un género, una etnia y una
-- discapacidad que nadie declaró: datos sensibles del artículo 5 de la Ley 1581
-- inventados sobre una persona real. Es lo contrario de lo que DEC-074 defendió
-- al negarse a precargar turnos. **Corregirlos por CU-008 es el primer acto que
-- el administrador debería hacer al entrar**, antes que cualquier otra cosa.
-- ---------------------------------------------------------------------------
\set cedula              '\'1010101010\''
\set fecha_expedicion    '\'2010-05-14\''
\set nombres             '\'NOMBRES DEL RESPONSABLE\''
\set apellidos           '\'APELLIDOS DEL RESPONSABLE\''
\set fecha_nacimiento    '\'1990-01-01\''
\set correo              '\'admin.rrhh@recuca.com\''
\set celular             '\'3000000000\''
\set nombre_cargo        '\'Responsable de RRHH y SST\''
\set area_cargo          '\'Administración\''
\set nombre_turno        '\'Administrativo\''
\set fecha_ingreso       '\'2026-01-02\''

BEGIN;

-- 1. El cargo (lo que hará CU-131 en adelante).
INSERT INTO empleados.cargo (nombre, area_dependencia, estado)
VALUES (:nombre_cargo, :area_cargo, 'ACTIVO');

-- 2. El turno (lo que hará CU-132 en adelante). El catálogo TURNO ya existe
--    creado y vacío desde la carga inicial: aquí solo se le añade un elemento.
INSERT INTO empleados.elemento_catalogo (catalogo_parametrico_id, nombre, orden, es_valor_oficial)
SELECT id, :nombre_turno, 1, false
FROM empleados.catalogo_parametrico WHERE codigo = 'TURNO';

-- 3. El empleado (lo que hará CU-007 en adelante). Los campos de selección del
--    perfil sociodemográfico toman el primer valor de su catálogo precargado;
--    el administrador los corregirá por CU-008 en su primer inicio de sesión.
INSERT INTO empleados.empleado (
  identidad_tipo, identidad_numero, identidad_fecha_expedicion, nombres, apellidos,
  fecha_nacimiento, correo, celular, cargo_id, turno_elemento_id, salario_base,
  eps, arl, fondo_pension, caja_compensacion, grupo_sanguineo,
  contacto_emergencia_nombre, contacto_emergencia_telefono, parentesco,
  genero_elemento_id, etnia_elemento_id, discapacidad_elemento_id, estado_civil_elemento_id,
  tipo_vivienda_elemento_id, medio_transporte_elemento_id, nivel_escolaridad_elemento_id,
  ciudad_residencia, personas_a_cargo, es_cabeza_de_familia)
SELECT 'CC', :cedula, :fecha_expedicion, :nombres, :apellidos,
       :fecha_nacimiento, :correo, :celular,
       (SELECT id FROM empleados.cargo WHERE nombre = :nombre_cargo),
       (SELECT e.id FROM empleados.elemento_catalogo e
          JOIN empleados.catalogo_parametrico p ON p.id = e.catalogo_parametrico_id
         WHERE p.codigo = 'TURNO' AND e.nombre = :nombre_turno),
       0,
       'POR DEFINIR','POR DEFINIR','POR DEFINIR','POR DEFINIR','O+',
       'POR DEFINIR','0000000000','POR DEFINIR',
       (SELECT min(e.id) FROM empleados.elemento_catalogo e JOIN empleados.catalogo_parametrico p ON p.id = e.catalogo_parametrico_id WHERE p.codigo = 'GENERO'),
       (SELECT min(e.id) FROM empleados.elemento_catalogo e JOIN empleados.catalogo_parametrico p ON p.id = e.catalogo_parametrico_id WHERE p.codigo = 'ETNIA'),
       (SELECT min(e.id) FROM empleados.elemento_catalogo e JOIN empleados.catalogo_parametrico p ON p.id = e.catalogo_parametrico_id WHERE p.codigo = 'DISCAPACIDAD'),
       (SELECT min(e.id) FROM empleados.elemento_catalogo e JOIN empleados.catalogo_parametrico p ON p.id = e.catalogo_parametrico_id WHERE p.codigo = 'ESTADO_CIVIL'),
       (SELECT min(e.id) FROM empleados.elemento_catalogo e JOIN empleados.catalogo_parametrico p ON p.id = e.catalogo_parametrico_id WHERE p.codigo = 'TIPO_VIVIENDA'),
       (SELECT min(e.id) FROM empleados.elemento_catalogo e JOIN empleados.catalogo_parametrico p ON p.id = e.catalogo_parametrico_id WHERE p.codigo = 'MEDIO_TRANSPORTE'),
       (SELECT min(e.id) FROM empleados.elemento_catalogo e JOIN empleados.catalogo_parametrico p ON p.id = e.catalogo_parametrico_id WHERE p.codigo = 'NIVEL_ESCOLARIDAD'),
       'POR DEFINIR', 0, false;

-- 4. Su primer periodo laboral (DEC-076). Sin él, la ficha no tendría fecha de
--    ingreso y ningún documento sabría a qué vínculo pertenece. La base NO obliga
--    a que exista: uq_periodo_uno_vigente garantiza a lo sumo uno, no al menos uno.
INSERT INTO empleados.periodo_laboral (empleado_id, numero_vinculo, fecha_inicio, estado)
SELECT id, 1, :fecha_ingreso, 'VIGENTE'
FROM empleados.empleado WHERE identidad_numero = :cedula;

-- 5. La auditoría de lo anterior (RN-07).
--    DEC-078 descartó la opción B con el argumento de que C no abre superficie sin
--    autenticar, pero la ventaja que B tenía —«todo por el camino real, con
--    auditoría»— se perdía por el camino: sin esto, los cuatro primeros registros
--    del sistema serían los únicos sin trazabilidad, y son los del administrador.
--    origen_cambio SISTEMA y cuenta_acceso_id nulo porque todavía no hay cuentas.
INSERT INTO compartido.registro_auditoria
  (ocurrido_en, accion, entidad_tipo, entidad_id, resultado, motivo, origen_cambio)
SELECT now(), 'CARGO_CREADO', 'cargo', id, 'EXITOSO',
       'Semilla de puesta en marcha (DEC-078)', 'SISTEMA'
FROM empleados.cargo WHERE nombre = :nombre_cargo;

INSERT INTO compartido.registro_auditoria
  (ocurrido_en, accion, entidad_tipo, entidad_id, resultado, motivo, origen_cambio)
SELECT now(), 'TURNO_CREADO', 'elemento_catalogo', e.id, 'EXITOSO',
       'Semilla de puesta en marcha (DEC-078)', 'SISTEMA'
FROM empleados.elemento_catalogo e
JOIN empleados.catalogo_parametrico p ON p.id = e.catalogo_parametrico_id
WHERE p.codigo = 'TURNO' AND e.nombre = :nombre_turno;

INSERT INTO compartido.registro_auditoria
  (ocurrido_en, accion, entidad_tipo, entidad_id, empleado_id, resultado, motivo, origen_cambio)
SELECT now(), 'EMPLEADO_REGISTRADO', 'empleado', id, id, 'EXITOSO',
       'Semilla de puesta en marcha (DEC-078). Campos sociodemográficos por defecto: corregir por CU-008',
       'SISTEMA'
FROM empleados.empleado WHERE identidad_numero = :cedula;

COMMIT;

-- Id que hay que pasar a CU-133 como empleadoIdAdministrador.
SELECT id AS "empleadoIdAdministrador", correo AS "correoAdministrador"
FROM empleados.empleado WHERE identidad_numero = :cedula;
