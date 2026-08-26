-- ============================================================================
-- V11 · Carga inicial de catálogos (Anexos B y D, RF-NOT-02, RF-SST-01)
-- Recuca — SG de SST y RRHH · esquema físico v2.0 · PostgreSQL 18 (DEC-041)
-- Migración generada desde el esquema verificado; NO editar una migración ya
-- aplicada: los cambios van en una migración nueva (Flyway calcula la suma de
-- verificación de cada archivo y falla si un archivo aplicado cambia).
-- ============================================================================

-- ============================================================================
-- CARGA INICIAL
-- ============================================================================
-- NOTA SOBRE EL ALCANCE DE LA CARGA INICIAL
-- Se precargan unicamente los dominios de valores que el Anexo D del Analisis
-- de Requisitos v3.1 fija de antemano (RF-EMP-15), mas los tipos de documento
-- del Anexo B, los hitos de anticipacion de RF-NOT-02 y las matrices maestras
-- de RF-SST-01. Quedan DELIBERADAMENTE VACIOS:
--   * empleados.cargo            -> son propios de Recuca, no los define ningun
--                                   anexo; los crea el administrador (RF-EMP-11).
--   * catalogo TURNO             -> igual razon (RF-EMP-13). El turno es un dato
--                                   descriptivo, no una jornada (RN-17).
-- Consecuencia operativa: antes de crear el primer empleado el administrador
-- debe registrar al menos un cargo y al menos un turno, porque empleado.cargo_id
-- y empleado.turno_elemento_id son NOT NULL. Precargarlos con valores inventados
-- seria peor: introduciria datos que nadie valido y que quedarian en la ficha.
INSERT INTO empleados.catalogo_parametrico (codigo, nombre, es_clasificacion_oficial, fuente_oficial) VALUES
 ('TURNO','Turnos', false, NULL),
 ('GENERO','Género', false, NULL),
 ('ETNIA','Etnia', true, 'DANE — autorreconocimiento étnico'),
 ('DISCAPACIDAD','Discapacidad', true, 'Registro de Localización y Caracterización de Personas con Discapacidad — Ministerio de Salud'),
 ('ESTADO_CIVIL','Estado civil', false, NULL),
 ('TIPO_VIVIENDA','Tipo de vivienda', false, NULL),
 ('MEDIO_TRANSPORTE','Medio de transporte habitual', false, NULL),
 ('NIVEL_SISBEN','Nivel Sisbén', true, 'Sisbén metodología IV'),
 ('NIVEL_ESCOLARIDAD','Nivel de escolaridad', false, NULL),
 ('ESTADO_CAMBIO_SGSST','Estado del cambio del SG-SST', false, NULL);

INSERT INTO empleados.elemento_catalogo (catalogo_parametrico_id, nombre, orden, es_valor_oficial)
SELECT c.id, v.nombre, v.orden, c.es_clasificacion_oficial
FROM empleados.catalogo_parametrico c
JOIN (VALUES
 ('GENERO','Masculino',1),('GENERO','Femenino',2),('GENERO','Otro',3),('GENERO','Prefiere no declararlo',4),
 ('ETNIA','Indígena',1),('ETNIA','Gitano (Rrom)',2),
 ('ETNIA','Raizal del Archipiélago de San Andrés y Providencia',3),
 ('ETNIA','Palenquero de San Basilio',4),
 ('ETNIA','Negro, mulato, afrodescendiente o afrocolombiano',5),
 ('ETNIA','Ninguno de los anteriores',6),
 ('DISCAPACIDAD','Ninguna',1),('DISCAPACIDAD','Física',2),('DISCAPACIDAD','Visual',3),
 ('DISCAPACIDAD','Auditiva',4),('DISCAPACIDAD','Sordoceguera',5),('DISCAPACIDAD','Intelectual',6),
 ('DISCAPACIDAD','Psicosocial',7),('DISCAPACIDAD','Múltiple',8),
 ('ESTADO_CIVIL','Soltero',1),('ESTADO_CIVIL','Casado',2),('ESTADO_CIVIL','Unión libre',3),
 ('ESTADO_CIVIL','Separado',4),('ESTADO_CIVIL','Divorciado',5),('ESTADO_CIVIL','Viudo',6),
 ('TIPO_VIVIENDA','Propia',1),('TIPO_VIVIENDA','Familiar',2),('TIPO_VIVIENDA','Arrendada',3),('TIPO_VIVIENDA','Compartida',4),
 ('MEDIO_TRANSPORTE','A pie',1),('MEDIO_TRANSPORTE','Bicicleta',2),('MEDIO_TRANSPORTE','Motocicleta',3),
 ('MEDIO_TRANSPORTE','Transporte público',4),('MEDIO_TRANSPORTE','Vehículo particular',5),('MEDIO_TRANSPORTE','Transporte de la empresa',6),
 ('NIVEL_SISBEN','No clasificado',1),('NIVEL_SISBEN','Grupo A',2),('NIVEL_SISBEN','Grupo B',3),
 ('NIVEL_SISBEN','Grupo C',4),('NIVEL_SISBEN','Grupo D',5),
 ('NIVEL_ESCOLARIDAD','Ninguno',1),('NIVEL_ESCOLARIDAD','Primaria incompleta',2),('NIVEL_ESCOLARIDAD','Primaria completa',3),
 ('NIVEL_ESCOLARIDAD','Bachillerato incompleto',4),('NIVEL_ESCOLARIDAD','Bachillerato completo',5),
 ('NIVEL_ESCOLARIDAD','Técnico',6),('NIVEL_ESCOLARIDAD','Tecnólogo',7),('NIVEL_ESCOLARIDAD','Universitario',8),
 ('NIVEL_ESCOLARIDAD','Especialización',9),('NIVEL_ESCOLARIDAD','Maestría o doctorado',10),
 ('ESTADO_CAMBIO_SGSST','Identificado',1),('ESTADO_CAMBIO_SGSST','En evaluación',2),
 ('ESTADO_CAMBIO_SGSST','En implementación',3),('ESTADO_CAMBIO_SGSST','Implementado',4),('ESTADO_CAMBIO_SGSST','Cerrado',5)
) AS v(catalogo, nombre, orden) ON v.catalogo = c.codigo;

INSERT INTO documental.tipo_documento (nombre, obligatoriedad, vigencia_referencia) VALUES
 ('Inducción','OBLIGATORIO','No aplica'),
 ('Hoja de vida','OBLIGATORIO','No aplica'),
 ('Afiliación seguridad social','OBLIGATORIO','No aplica'),
 ('ARL','OBLIGATORIO','No aplica'),
 ('Fondo de pensión','OBLIGATORIO','No aplica'),
 ('Cesantías','OPCIONAL','No aplica'),
 ('Caja de compensación','OBLIGATORIO','No aplica'),
 ('Certificado EPS','OBLIGATORIO','No aplica'),
 ('Exámenes ocupacionales','OBLIGATORIO','Cada 2 años'),
 ('Esquema de vacunación','OBLIGATORIO','No aplica'),
 ('Dotación','OPCIONAL','Variable'),
 ('Certificado de trabajo en alturas','CONDICIONADO_AL_CARGO','Cada 18 meses'),
 ('Certificación de manipulación de alimentos','CONDICIONADO_AL_CARGO','Variable'),
 ('Certificación de guía turístico','CONDICIONADO_AL_CARGO','Variable');

INSERT INTO documental.tipo_documento_formato (tipo_documento_id, formato)
SELECT id, 'PDF' FROM documental.tipo_documento;

INSERT INTO notificaciones.configuracion_anticipacion (id) VALUES (1);
INSERT INTO notificaciones.hito_anticipacion (cantidad, unidad) VALUES (1,'MESES'), (15,'DIAS_CALENDARIO'), (8,'DIAS_CALENDARIO');

INSERT INTO matrices.definicion_matriz (codigo, nombre, modulo_dueno) VALUES
 ('MATRIZ_RIESGOS','Matriz de identificación de peligros y valoración de riesgos','sst'),
 ('MATRIZ_EPP','Matriz de elementos de protección personal por cargo','sst'),
 ('MATRIZ_LEGAL','Matriz legal','sst'),
 ('LISTADO_MAESTRO_PHVA','Listado maestro del ciclo PHVA','sst'),
 ('PLANILLAS_PILA','Planillas PILA','seguridad_social'),
 ('CRONOGRAMA_SST','Cronograma de actividades SST','capacitaciones'),
 ('CRONOGRAMA_TALENTO_HUMANO','Cronograma de actividades de Talento Humano','capacitaciones');

INSERT INTO matrices.columna_matriz (definicion_matriz_id, nombre, tipo_dato, obligatoria, orden)
SELECT m.id, v.nombre, v.tipo, v.oblig, v.orden
FROM matrices.definicion_matriz m
JOIN (VALUES
 ('Nivel de riesgo','TEXTO',true,1),('Proceso','TEXTO',true,2),('Actividad','TEXTO',true,3),
 ('Cargo','SELECCION_DE_CARGO',true,4),('Peligro','TEXTO',true,5),('Tipo de peligro','TEXTO',true,6),
 ('Descripción del peligro','TEXTO',false,7),('Intervención realizada','TEXTO',false,8),
 ('Evidencia fotográfica','ARCHIVO',false,9),('Fecha','FECHA',true,10)
) AS v(nombre, tipo, oblig, orden) ON m.codigo = 'LISTADO_MAESTRO_PHVA';

INSERT INTO empleados.campo_empleado (codigo, nombre, grupo_anexo_d, tipo_dato, catalogo_parametrico_id, obligatorio, habilitable_por_solicitud, es_derivado, orden)
SELECT v.codigo, v.nombre, v.grupo, v.tipo,
       (SELECT id FROM empleados.catalogo_parametrico c WHERE c.codigo = v.catalogo),
       v.oblig, v.hab, v.der, v.orden
FROM (VALUES
 ('nombres','Nombres completos','IDENTIDAD','TEXTO',NULL,true,false,false,1),
 ('apellidos','Apellidos','IDENTIDAD','TEXTO',NULL,true,false,false,2),
 ('identidad_tipo','Tipo de documento','IDENTIDAD','ENUMERACION_FIJA',NULL,true,false,false,3),
 ('identidad_numero','Número de documento','IDENTIDAD','TEXTO',NULL,true,false,false,4),
 ('identidad_fecha_expedicion','Fecha de expedición','IDENTIDAD','FECHA',NULL,true,false,false,5),
 ('fecha_nacimiento','Fecha de nacimiento','IDENTIDAD','FECHA',NULL,true,false,false,6),
 ('correo','Correo electrónico','IDENTIDAD','TEXTO',NULL,true,false,false,7),
 ('celular','Celular de contacto','IDENTIDAD','TEXTO',NULL,true,true,false,8),
 ('grupo_sanguineo','Grupo sanguíneo','MEDICA_EMERGENCIA','ENUMERACION_FIJA',NULL,true,false,false,9),
 ('contacto_emergencia_nombre','Contacto de emergencia','MEDICA_EMERGENCIA','TEXTO',NULL,true,true,false,10),
 ('parentesco','Parentesco','MEDICA_EMERGENCIA','TEXTO',NULL,true,true,false,11),
 ('contacto_emergencia_telefono','Teléfono de emergencia','MEDICA_EMERGENCIA','TEXTO',NULL,true,true,false,12),
 ('cargo_id','Cargo','LABORAL','SELECCION_DE_CARGO',NULL,true,false,false,13),
 ('area_dependencia','Área o dependencia','LABORAL','TEXTO',NULL,false,false,true,14),
 ('turno_elemento_id','Turno asignado','LABORAL','SELECCION_DE_CATALOGO','TURNO',true,false,false,15),
 ('salario_base','Salario base','LABORAL','MONEDA',NULL,true,false,false,16),
 ('eps','EPS','LABORAL','TEXTO',NULL,true,true,false,17),
 ('arl','ARL','LABORAL','TEXTO',NULL,true,true,false,18),
 ('fondo_pension','Fondo de pensión','LABORAL','TEXTO',NULL,true,true,false,19),
 ('caja_compensacion','Caja de compensación','LABORAL','TEXTO',NULL,true,true,false,20),
 ('fecha_ingreso','Fecha de ingreso','LABORAL','FECHA',NULL,false,false,true,21),
 ('tipo_contrato','Tipo de contrato','LABORAL','TEXTO',NULL,false,false,true,22),
 ('edad','Edad actual','SOCIAL','ENTERO',NULL,false,false,true,23),
 ('genero_elemento_id','Género','SOCIAL','SELECCION_DE_CATALOGO','GENERO',true,false,false,24),
 ('etnia_elemento_id','Etnia','SOCIAL','SELECCION_DE_CATALOGO','ETNIA',true,false,false,25),
 ('discapacidad_elemento_id','Discapacidad','SOCIAL','SELECCION_DE_CATALOGO','DISCAPACIDAD',true,false,false,26),
 ('estado_civil_elemento_id','Estado civil','SOCIAL','SELECCION_DE_CATALOGO','ESTADO_CIVIL',true,true,false,27),
 ('ciudad_residencia','Lugar de residencia','SOCIAL','TEXTO',NULL,true,true,false,28),
 ('tipo_vivienda_elemento_id','Tipo de vivienda','SOCIAL','SELECCION_DE_CATALOGO','TIPO_VIVIENDA',true,true,false,29),
 ('medio_transporte_elemento_id','Medio de transporte habitual','SOCIAL','SELECCION_DE_CATALOGO','MEDIO_TRANSPORTE',true,true,false,30),
 ('personas_a_cargo','Número de personas a cargo','SOCIAL','ENTERO',NULL,true,true,false,31),
 ('profesion','Profesión','SOCIAL','TEXTO',NULL,false,true,false,32),
 ('ingresos_adicionales','Ingresos mensuales adicionales','SOCIAL','MONEDA',NULL,false,true,false,33),
 ('nivel_sisben_elemento_id','Nivel Sisbén','SOCIAL','SELECCION_DE_CATALOGO','NIVEL_SISBEN',false,true,false,34),
 ('nivel_escolaridad_elemento_id','Nivel de escolaridad','SOCIAL','SELECCION_DE_CATALOGO','NIVEL_ESCOLARIDAD',true,true,false,35),
 ('es_cabeza_de_familia','¿Es cabeza de familia?','SOCIAL','BOOLEANO',NULL,true,true,false,36),
 ('habitos_vida_salud','Hábitos de vida y salud','INFORMACION_DE_VIDA','TEXTO',NULL,false,true,false,37),
 ('desplazamiento_casa_trabajo','Promedio de desplazamiento casa-trabajo','INFORMACION_DE_VIDA','TEXTO',NULL,false,true,false,38),
 ('hobby','Hobby / uso del tiempo libre','INFORMACION_DE_VIDA','TEXTO',NULL,false,true,false,39),
 ('talla_superior','Talla de camisa o superior','TALLAS','TEXTO',NULL,false,true,false,40),
 ('talla_inferior','Talla de pantalón o inferior','TALLAS','TEXTO',NULL,false,true,false,41),
 ('talla_calzado','Talla de calzado','TALLAS','TEXTO',NULL,false,true,false,42)
) AS v(codigo, nombre, grupo, tipo, catalogo, oblig, hab, der, orden);

