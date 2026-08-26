-- =====================================================================
--  RECUCA - Sistema Integral de Gestion de RRHH y SST
--  ESQUEMA FISICO POSTGRESQL - v2.0
--  Generado: 2026-08-19
--  Motor objetivo: PostgreSQL 18 (DEC-041)
--  Conforme a: MER Recuca v1.0 (Partes 1 y 2), Decisiones DEC-001..DEC-055,
--              Analisis de Requisitos v3.1, Arquitectura.md, ReglasNegocio.md
--
--  Convencion de nomenclatura: snake_case en espanol, entidades en SINGULAR.
--  Claves primarias: bigint GENERATED ALWAYS AS IDENTITY (ABIERTO-31 / DEC-046).
--  Un esquema PostgreSQL por contexto delimitado (Arquitectura.md seccion 3).
--
--  ORDEN DE EJECUCION: este archivo es la concatenacion ordenada de los
--  nueve archivos modulares. Ejecutar de principio a fin en una BD vacia.
-- =====================================================================

-- ============================================================================
-- SG de SST y RRHH «Recuca» — ESQUEMA FÍSICO v2.0
-- Derivado del Modelo Entidad-Relación v1.0 (Partes 1 y 2, 18 ago 2026)
-- Motor: PostgreSQL 18 (DEC-041) · Hosting: Railway (DEC-042)
-- Convenciones del MER §2: snake_case SINGULAR · PK técnica `id` · FK
-- `<tabla>_id` · `fecha_*` fechas de negocio · `*_en` instantes · estados como
-- columna de texto con CHECK (criterio C4), no como tipo enumerado.
-- Criterios aplicados: C1 a C11 del MER Parte 1.
-- ============================================================================

CREATE EXTENSION IF NOT EXISTS citext;
CREATE EXTENSION IF NOT EXISTS btree_gist;
CREATE EXTENSION IF NOT EXISTS pgcrypto;
CREATE EXTENSION IF NOT EXISTS pg_trgm;

CREATE SCHEMA compartido;       COMMENT ON SCHEMA compartido IS 'Esquema compartido creado al cerrar ABIERTO-30 del MER. Aloja las dos tablas que sirven a varios contextos y no pertenecen a ninguno: el registro de auditoría y los avisos de vencimiento emitidos.';
CREATE SCHEMA seguridad;        COMMENT ON SCHEMA seguridad IS 'Contexto de autenticación: cuentas de acceso, sesiones, recuperación de contraseña e historial criptográfico (MER §5).';
CREATE SCHEMA empleados;        COMMENT ON SCHEMA empleados IS 'Contexto del empleado: ficha, periodos laborales, catálogos administrables, metadatos de campos y solicitudes de habilitación (MER §6).';
CREATE SCHEMA documental;       COMMENT ON SCHEMA documental IS 'Documentos del empleado, sus tipos, vigencias y versionado (MER §7).';
CREATE SCHEMA contratos;        COMMENT ON SCHEMA contratos IS 'Ciclo de vida contractual, plantillas y documentos generados (MER §8).';
CREATE SCHEMA novedades;        COMMENT ON SCHEMA novedades IS 'Novedades de ausentismo, soportes y saldo de vacaciones (MER §9).';
CREATE SCHEMA asistencia;       COMMENT ON SCHEMA asistencia IS 'Marcaciones e integración Hikvision. Bitácora de consulta, sin motor de reglas (MER §10, RN-17, RN-18).';
CREATE SCHEMA seguridad_social; COMMENT ON SCHEMA seguridad_social IS 'Planillas PILA y su cobertura por empleado (MER §11).';
CREATE SCHEMA notificaciones;   COMMENT ON SCHEMA notificaciones IS 'Bandeja interna y configuración de anticipación de alertas (MER §12).';
CREATE SCHEMA biblioteca;       COMMENT ON SCHEMA biblioteca IS 'Bibliotecas documentales genéricas: carpetas, archivos y versionado (MER §14).';
CREATE SCHEMA matrices;         COMMENT ON SCHEMA matrices IS 'Motor genérico de matrices dirigido por metadatos (MER §15, DEC-020, DEC-036).';
CREATE SCHEMA firma;            COMMENT ON SCHEMA firma IS 'Solicitudes de firma digital y evidencia de trazabilidad (MER §16).';
CREATE SCHEMA capacitaciones;   COMMENT ON SCHEMA capacitaciones IS 'Actividades, sesiones, cuestionarios, asistencias, capacitaciones externas e inducciones (MER §17).';
CREATE SCHEMA sst;              COMMENT ON SCHEMA sst IS 'Sistema de Gestión de SST: evaluaciones médicas, profesiograma, salud, reuniones, investigaciones, cambios, indicadores y documentos controlados (MER §18).';
CREATE SCHEMA reportes;         COMMENT ON SCHEMA reportes IS 'Sin tablas. Publica únicamente vistas de solo lectura para lo derivable (MER §21.1, criterio C11).';

-- ---------------------------------------------------------------------------
-- empleados.cargo
-- ---------------------------------------------------------------------------
CREATE TABLE empleados.cargo (
    id                bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    nombre            citext       NOT NULL,
    area_dependencia  varchar(120) NOT NULL,
    estado            varchar(15)  NOT NULL DEFAULT 'ACTIVO',
    CONSTRAINT uq_cargo_nombre UNIQUE (nombre),
    CONSTRAINT ck_cargo_estado CHECK (estado IN ('ACTIVO','DESACTIVADO'))
);
COMMENT ON TABLE  empleados.cargo IS 'Catálogo administrable de cargos (RF-EMP-11, CU-131). Conserva entidad propia y no se resuelve por el mecanismo genérico de catálogos paramétricos porque almacena además el área o dependencia (DEC-024).';
COMMENT ON COLUMN empleados.cargo.id IS 'Clave primaria técnica.';
COMMENT ON COLUMN empleados.cargo.nombre IS 'Denominación única del cargo. Tipo citext: sin unicidad insensible a mayúsculas, «Mesero» y «mesero» serían cargos distintos y la obligatoriedad documental condicionada fallaría en silencio (CU-131 FE-01, DEC-018).';
COMMENT ON COLUMN empleados.cargo.area_dependencia IS 'Área o dependencia. Vive aquí y en ningún otro sitio salvo la copia congelada del contrato (DEC-021, RN-21, DEC-033-bis).';
COMMENT ON COLUMN empleados.cargo.estado IS 'ACTIVO o DESACTIVADO. Los cargos se desactivan, nunca se eliminan (RN-19, C6).';

CREATE INDEX ix_cargo_estado ON empleados.cargo (estado);
COMMENT ON INDEX empleados.ix_cargo_estado IS 'Selección de cargos activos en formularios y filtros.';

-- ---------------------------------------------------------------------------
-- empleados.catalogo_parametrico · empleados.elemento_catalogo
-- ---------------------------------------------------------------------------
CREATE TABLE empleados.catalogo_parametrico (
    id                       bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    codigo                   varchar(40)  NOT NULL,
    nombre                   varchar(120) NOT NULL,
    es_clasificacion_oficial boolean      NOT NULL DEFAULT false,
    fuente_oficial           varchar(160),
    CONSTRAINT uq_catalogo_codigo UNIQUE (codigo),
    CONSTRAINT ck_catalogo_fuente CHECK (NOT es_clasificacion_oficial OR fuente_oficial IS NOT NULL)
);
COMMENT ON TABLE  empleados.catalogo_parametrico IS 'Los catálogos administrables del sistema (RF-EMP-13, RF-EMP-15, DEC-027). Una sola pareja de tablas para todos ellos, por directriz de cumplimiento obligatorio de DEC-027: catálogos separados habrían multiplicado el mismo código de administración.';
COMMENT ON COLUMN empleados.catalogo_parametrico.id IS 'Clave primaria técnica.';
COMMENT ON COLUMN empleados.catalogo_parametrico.codigo IS 'Código estable e inmutable del catálogo. Diez de origen: los nueve del Anexo D más ESTADO_CAMBIO_SGSST (DEC-040).';
COMMENT ON COLUMN empleados.catalogo_parametrico.nombre IS 'Nombre legible mostrado en la administración de CU-132.';
COMMENT ON COLUMN empleados.catalogo_parametrico.es_clasificacion_oficial IS 'Verdadero en etnia, discapacidad y nivel Sisbén. Sustenta la advertencia de CU-132 FE-04 al desactivar un valor oficial.';
COMMENT ON COLUMN empleados.catalogo_parametrico.fuente_oficial IS 'Entidad que fija la clasificación: DANE, RLCPD del Ministerio de Salud, Sisbén metodología IV.';

CREATE TABLE empleados.elemento_catalogo (
    id                       bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    catalogo_parametrico_id  bigint      NOT NULL REFERENCES empleados.catalogo_parametrico(id) ON DELETE RESTRICT,
    nombre                   citext      NOT NULL,
    orden                    smallint    NOT NULL DEFAULT 0,
    es_valor_oficial         boolean     NOT NULL DEFAULT false,
    estado                   varchar(15) NOT NULL DEFAULT 'ACTIVO',
    CONSTRAINT uq_elemento_nombre UNIQUE (catalogo_parametrico_id, nombre),
    CONSTRAINT ck_elemento_estado CHECK (estado IN ('ACTIVO','DESACTIVADO')),
    CONSTRAINT ck_elemento_orden  CHECK (orden >= 0)
);
COMMENT ON TABLE  empleados.elemento_catalogo IS 'Valores de cada catálogo paramétrico. Con texto libre, «Afro», «afrodescendiente» y «Negro» serían tres etnias distintas y ningún gráfico podría construirse (RF-HOJ-02, DEC-027). INV-CAT-01.';
COMMENT ON COLUMN empleados.elemento_catalogo.id IS 'Clave primaria técnica.';
COMMENT ON COLUMN empleados.elemento_catalogo.catalogo_parametrico_id IS 'Catálogo al que pertenece el valor.';
COMMENT ON COLUMN empleados.elemento_catalogo.nombre IS 'Denominación del valor, única dentro de su catálogo e insensible a mayúsculas (INV-CAT-01).';
COMMENT ON COLUMN empleados.elemento_catalogo.orden IS 'Orden de presentación definido por el administrador (CU-132 paso 6).';
COMMENT ON COLUMN empleados.elemento_catalogo.es_valor_oficial IS 'Marca los valores procedentes de una clasificación oficial colombiana.';
COMMENT ON COLUMN empleados.elemento_catalogo.estado IS 'Desactivar retira el valor de la selección; los empleados que lo tienen asignado lo conservan (CU-132 FA-01).';

CREATE INDEX ix_elemento_catalogo_activo ON empleados.elemento_catalogo (catalogo_parametrico_id, orden) WHERE estado = 'ACTIVO';
COMMENT ON INDEX empleados.ix_elemento_catalogo_activo IS 'Carga ordenada de los valores seleccionables de un catálogo.';

-- ---------------------------------------------------------------------------
-- empleados.empleado
-- ---------------------------------------------------------------------------
CREATE TABLE empleados.empleado (
    id                            bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    identidad_tipo                varchar(20)   NOT NULL,
    identidad_numero              citext        NOT NULL,
    identidad_fecha_expedicion    date          NOT NULL,
    nombres                       varchar(120)  NOT NULL,
    apellidos                     varchar(120)  NOT NULL,
    fecha_nacimiento              date          NOT NULL,
    correo                        citext        NOT NULL,
    celular                       varchar(25)   NOT NULL,
    estado                        varchar(15)   NOT NULL DEFAULT 'ACTIVO',
    cargo_id                      bigint        NOT NULL REFERENCES empleados.cargo(id) ON DELETE RESTRICT,
    turno_elemento_id             bigint        NOT NULL REFERENCES empleados.elemento_catalogo(id) ON DELETE RESTRICT,
    salario_base                  numeric(14,2) NOT NULL,
    eps                           varchar(120)  NOT NULL,
    arl                           varchar(120)  NOT NULL,
    fondo_pension                 varchar(120)  NOT NULL,
    caja_compensacion             varchar(120)  NOT NULL,
    grupo_sanguineo               varchar(4)    NOT NULL,
    contacto_emergencia_nombre    varchar(160)  NOT NULL,
    contacto_emergencia_telefono  varchar(25)   NOT NULL,
    parentesco                    varchar(60)   NOT NULL,
    genero_elemento_id            bigint        NOT NULL REFERENCES empleados.elemento_catalogo(id) ON DELETE RESTRICT,
    etnia_elemento_id             bigint        NOT NULL REFERENCES empleados.elemento_catalogo(id) ON DELETE RESTRICT,
    discapacidad_elemento_id      bigint        NOT NULL REFERENCES empleados.elemento_catalogo(id) ON DELETE RESTRICT,
    estado_civil_elemento_id      bigint        NOT NULL REFERENCES empleados.elemento_catalogo(id) ON DELETE RESTRICT,
    tipo_vivienda_elemento_id     bigint        NOT NULL REFERENCES empleados.elemento_catalogo(id) ON DELETE RESTRICT,
    medio_transporte_elemento_id  bigint        NOT NULL REFERENCES empleados.elemento_catalogo(id) ON DELETE RESTRICT,
    nivel_escolaridad_elemento_id bigint        NOT NULL REFERENCES empleados.elemento_catalogo(id) ON DELETE RESTRICT,
    nivel_sisben_elemento_id      bigint        REFERENCES empleados.elemento_catalogo(id) ON DELETE RESTRICT,
    ciudad_residencia             varchar(120)  NOT NULL,
    profesion                     varchar(160),
    personas_a_cargo              smallint      NOT NULL,
    ingresos_adicionales          numeric(14,2),
    es_cabeza_de_familia          boolean       NOT NULL,
    habitos_vida_salud            bytea,
    desplazamiento_casa_trabajo   varchar(160),
    hobby                         varchar(255),
    talla_superior                varchar(20),
    talla_inferior                varchar(20),
    talla_calzado                 varchar(20),
    CONSTRAINT uq_empleado_identidad      UNIQUE (identidad_numero),
    CONSTRAINT uq_empleado_correo         UNIQUE (correo),
    CONSTRAINT ck_empleado_identidad_tipo CHECK (identidad_tipo IN ('CC','CE','PASAPORTE','PERMISO_ESPECIAL')),
    CONSTRAINT ck_empleado_estado         CHECK (estado IN ('ACTIVO','RETIRADO')),
    CONSTRAINT ck_empleado_grupo_sanguineo CHECK (grupo_sanguineo IN ('O+','O-','A+','A-','B+','B-','AB+','AB-')),
    CONSTRAINT ck_empleado_nacimiento     CHECK (fecha_nacimiento < CURRENT_DATE),
    CONSTRAINT ck_empleado_expedicion     CHECK (identidad_fecha_expedicion > fecha_nacimiento),
    CONSTRAINT ck_empleado_salario        CHECK (salario_base >= 0),
    CONSTRAINT ck_empleado_personas       CHECK (personas_a_cargo >= 0),
    CONSTRAINT ck_empleado_ingresos       CHECK (ingresos_adicionales IS NULL OR ingresos_adicionales >= 0),
    CONSTRAINT ck_empleado_correo_formato CHECK (correo ~ '^[^@[:space:]]+@[^@[:space:]]+\.[A-Za-z]{2,}$')
);
COMMENT ON TABLE  empleados.empleado IS 'Ficha del empleado, agregado raíz del sistema (MER §6.1). LO QUE NO ESTÁ, por criterio C11 y RN-21: edad, área o dependencia, tipo de contrato y fecha de ingreso. Los cuatro se derivan y ninguno tiene columna.';
COMMENT ON COLUMN empleados.empleado.id IS 'Clave primaria técnica, no la cédula (DEC-001): usarla como PK propagaría un dato personal a todas las tablas relacionadas e impediría corregir un error de digitación (Ley 1581, minimización).';
COMMENT ON COLUMN empleados.empleado.identidad_tipo IS 'Objeto de valor DocumentoIdentidad embebido con prefijo (criterio C2). Dominio fijado por la Registraduría, no ampliable: CHECK y no catálogo (C4).';
COMMENT ON COLUMN empleados.empleado.identidad_numero IS 'Número de cédula. Único e inmutable (RN-01, INV-EMP-02). Se admiten homónimos; cédulas duplicadas no.';
COMMENT ON COLUMN empleados.empleado.identidad_fecha_expedicion IS 'Fecha de expedición del documento (Anexo D).';
COMMENT ON COLUMN empleados.empleado.nombres IS 'Nombres completos (Anexo D).';
COMMENT ON COLUMN empleados.empleado.apellidos IS 'Apellidos (Anexo D).';
COMMENT ON COLUMN empleados.empleado.fecha_nacimiento IS 'No futura (CU-007 FE-03). La edad NO se almacena: se calcula desde aquí (RF-EMP-08, C11).';
COMMENT ON COLUMN empleados.empleado.correo IS 'Correo electrónico, único. Identificador de acceso de la cuenta y canal de recuperación (RF-USR-01). Inmutable tras el primer inicio de sesión (DEC-017, INV-CTA-05).';
COMMENT ON COLUMN empleados.empleado.celular IS 'Celular de contacto (Anexo D).';
COMMENT ON COLUMN empleados.empleado.estado IS 'ACTIVO o RETIRADO. Determina la visibilidad en listados (RN-04) y el estado de la cuenta (RN-11).';
COMMENT ON COLUMN empleados.empleado.cargo_id IS 'Cargo del catálogo administrable (RF-EMP-11). De él se deriva el área mostrada en la ficha (RN-21).';
COMMENT ON COLUMN empleados.empleado.turno_elemento_id IS 'Turno del catálogo paramétrico TURNO (RF-EMP-13). Dato descriptivo: no es jornada ni horario y no contradice RN-17.';
COMMENT ON COLUMN empleados.empleado.salario_base IS 'Salario base en pesos. Permanece en la ficha y no se traslada al contrato (DEC-022); su histórico se reconstruye desde compartido.registro_auditoria.';
COMMENT ON COLUMN empleados.empleado.eps IS 'Entidad Promotora de Salud (Anexo D).';
COMMENT ON COLUMN empleados.empleado.arl IS 'Administradora de Riesgos Laborales (Anexo D).';
COMMENT ON COLUMN empleados.empleado.fondo_pension IS 'Fondo de pensiones (Anexo D).';
COMMENT ON COLUMN empleados.empleado.caja_compensacion IS 'Caja de compensación familiar (Anexo D).';
COMMENT ON COLUMN empleados.empleado.grupo_sanguineo IS 'Clasificación ABO/Rh. Enumeración fija: el dominio lo determina la medicina, no la empresa (C4).';
COMMENT ON COLUMN empleados.empleado.contacto_emergencia_nombre IS 'Nombre del contacto de emergencia (Anexo D).';
COMMENT ON COLUMN empleados.empleado.contacto_emergencia_telefono IS 'Teléfono del contacto de emergencia (Anexo D).';
COMMENT ON COLUMN empleados.empleado.parentesco IS 'Parentesco del contacto de emergencia (Anexo D).';
COMMENT ON COLUMN empleados.empleado.genero_elemento_id IS 'Género, del catálogo GENERO (RF-EMP-15).';
COMMENT ON COLUMN empleados.empleado.etnia_elemento_id IS 'Autorreconocimiento étnico, catálogo ETNIA precargado con las seis categorías del DANE. Dato sensible del artículo 5 de la Ley 1581: acceso por rol y descarga auditada (CU-019).';
COMMENT ON COLUMN empleados.empleado.discapacidad_elemento_id IS 'Condición de discapacidad, catálogo precargado con el RLCPD. Dato sensible del artículo 5 de la Ley 1581.';
COMMENT ON COLUMN empleados.empleado.estado_civil_elemento_id IS 'Estado civil, del catálogo ESTADO_CIVIL.';
COMMENT ON COLUMN empleados.empleado.tipo_vivienda_elemento_id IS 'Tipo de vivienda, del catálogo TIPO_VIVIENDA.';
COMMENT ON COLUMN empleados.empleado.medio_transporte_elemento_id IS 'Medio de transporte habitual, insumo de la matriz de riesgos.';
COMMENT ON COLUMN empleados.empleado.nivel_escolaridad_elemento_id IS 'Nivel de escolaridad, del catálogo NIVEL_ESCOLARIDAD.';
COMMENT ON COLUMN empleados.empleado.nivel_sisben_elemento_id IS 'Grupo Sisbén IV. Opcional según el Anexo D. Se registra el grupo, no el subgrupo.';
COMMENT ON COLUMN empleados.empleado.ciudad_residencia IS 'Ciudad de residencia (Anexo D, texto libre).';
COMMENT ON COLUMN empleados.empleado.profesion IS 'Profesión. Campo opcional (Anexo D).';
COMMENT ON COLUMN empleados.empleado.personas_a_cargo IS 'Número de personas a cargo, no negativo (Anexo D).';
COMMENT ON COLUMN empleados.empleado.ingresos_adicionales IS 'Ingresos mensuales adicionales en pesos. Opcional (Anexo D).';
COMMENT ON COLUMN empleados.empleado.es_cabeza_de_familia IS 'Indicador de cabeza de familia (Anexo D).';
COMMENT ON COLUMN empleados.empleado.habitos_vida_salud IS 'Hábitos de vida y salud, insumo del PVL. CIFRADO a nivel de columna con pgcrypto por ser dato de salud, categoría sensible del artículo 5 de la Ley 1581 (criterio C10). De ahí el tipo bytea.';
COMMENT ON COLUMN empleados.empleado.desplazamiento_casa_trabajo IS 'Promedio de desplazamiento casa-trabajo. Opcional (Anexo D).';
COMMENT ON COLUMN empleados.empleado.hobby IS 'Uso del tiempo libre. Opcional (Anexo D).';
COMMENT ON COLUMN empleados.empleado.talla_superior IS 'Talla de camisa o prenda superior, para dotación y EPP.';
COMMENT ON COLUMN empleados.empleado.talla_inferior IS 'Talla de pantalón o prenda inferior, para dotación y EPP.';
COMMENT ON COLUMN empleados.empleado.talla_calzado IS 'Talla de calzado, para dotación y EPP.';

CREATE INDEX ix_empleado_estado ON empleados.empleado (estado);
CREATE INDEX ix_empleado_cargo  ON empleados.empleado (cargo_id);
CREATE INDEX ix_empleado_turno  ON empleados.empleado (turno_elemento_id);
CREATE INDEX ix_empleado_nombre ON empleados.empleado USING gin ((apellidos || ' ' || nombres) gin_trgm_ops);
COMMENT ON INDEX empleados.ix_empleado_estado IS 'Filtro por defecto de RN-04. El MER §19 la señala como la consulta más frecuente del sistema.';
COMMENT ON INDEX empleados.ix_empleado_cargo  IS 'Filtros por cargo y, a través de él, por área (CU-016).';
COMMENT ON INDEX empleados.ix_empleado_turno  IS 'Filtro por turno de CU-016.';
COMMENT ON INDEX empleados.ix_empleado_nombre IS 'Búsqueda por nombre parcial en CU-016, tolerante a coincidencias no exactas.';

-- ---------------------------------------------------------------------------
-- empleados.periodo_laboral
-- ---------------------------------------------------------------------------
CREATE TABLE empleados.periodo_laboral (
    id                   bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    empleado_id          bigint       NOT NULL REFERENCES empleados.empleado(id) ON DELETE RESTRICT,
    numero_vinculo       smallint     NOT NULL,
    fecha_inicio         date         NOT NULL,
    estado               varchar(10)  NOT NULL DEFAULT 'VIGENTE',
    fecha_retiro         date,
    motivo_retiro        varchar(20),
    observaciones_retiro varchar(500),
    CONSTRAINT uq_periodo_vinculo UNIQUE (empleado_id, numero_vinculo),
    CONSTRAINT ck_periodo_estado  CHECK (estado IN ('VIGENTE','CERRADO')),
    CONSTRAINT ck_periodo_motivo  CHECK (motivo_retiro IS NULL OR motivo_retiro IN ('RENUNCIA','DESPIDO','FIN_DE_CONTRATO','MUTUO_ACUERDO','OTRO')),
    CONSTRAINT ck_periodo_cierre  CHECK ((estado = 'CERRADO') = (fecha_retiro IS NOT NULL)),
    CONSTRAINT ck_periodo_fechas  CHECK (fecha_retiro IS NULL OR fecha_retiro >= fecha_inicio),
    CONSTRAINT ck_periodo_numero  CHECK (numero_vinculo >= 1)
);
COMMENT ON TABLE  empleados.periodo_laboral IS 'Vínculo completo de una persona con la empresa (RF-EMP-12, DEC-023). Es la columna que hace barato el archivado: cerrar un periodo es un cambio de estado en una fila, no una transacción sobre diez tablas (criterio C7).';
COMMENT ON COLUMN empleados.periodo_laboral.id IS 'Clave primaria técnica.';
COMMENT ON COLUMN empleados.periodo_laboral.empleado_id IS 'Empleado titular del vínculo. El reingreso no crea empleado nuevo: reactiva el existente (RN-13).';
COMMENT ON COLUMN empleados.periodo_laboral.numero_vinculo IS 'Consecutivo del vínculo para ese empleado, desde 1.';
COMMENT ON COLUMN empleados.periodo_laboral.fecha_inicio IS 'Fecha de ingreso. Origen del campo derivado «fecha de ingreso» que la ficha muestra sin almacenar (RN-21).';
COMMENT ON COLUMN empleados.periodo_laboral.estado IS 'VIGENTE o CERRADO. Un periodo cerrado no se reabre en ninguna circunstancia (RN-13).';
COMMENT ON COLUMN empleados.periodo_laboral.fecha_retiro IS 'Fecha de terminación del vínculo (RF-AUS-11). INV-PER-05 la liga al estado.';
COMMENT ON COLUMN empleados.periodo_laboral.motivo_retiro IS 'Motivo del retiro exigido por CU-017 paso 2.';
COMMENT ON COLUMN empleados.periodo_laboral.observaciones_retiro IS 'Detalle libre del retiro.';

CREATE UNIQUE INDEX uq_periodo_uno_vigente ON empleados.periodo_laboral (empleado_id) WHERE estado = 'VIGENTE';
CREATE INDEX ix_periodo_empleado_estado    ON empleados.periodo_laboral (empleado_id, estado);
COMMENT ON INDEX empleados.uq_periodo_uno_vigente IS 'INV-PER-01: a lo sumo un periodo vigente por empleado. Es la invariante que sostiene todo el archivado y sí es expresable en la base de datos.';
COMMENT ON INDEX empleados.ix_periodo_empleado_estado IS 'MER §19: la segunda consulta más frecuente, resolver el periodo vigente en cada consulta activa.';

-- ---------------------------------------------------------------------------
-- empleados.campo_empleado — tabla de metadatos
-- ---------------------------------------------------------------------------
CREATE TABLE empleados.campo_empleado (
    id                        bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    codigo                    varchar(60)  NOT NULL,
    nombre                    varchar(120) NOT NULL,
    grupo_anexo_d             varchar(30)  NOT NULL,
    tipo_dato                 varchar(25)  NOT NULL,
    catalogo_parametrico_id   bigint       REFERENCES empleados.catalogo_parametrico(id) ON DELETE RESTRICT,
    obligatorio               boolean      NOT NULL DEFAULT false,
    habilitable_por_solicitud boolean      NOT NULL DEFAULT false,
    es_derivado               boolean      NOT NULL DEFAULT false,
    orden                     smallint     NOT NULL DEFAULT 0,
    CONSTRAINT uq_campo_codigo UNIQUE (codigo),
    CONSTRAINT ck_campo_grupo  CHECK (grupo_anexo_d IN ('IDENTIDAD','MEDICA_EMERGENCIA','LABORAL','SOCIAL','INFORMACION_DE_VIDA','TALLAS')),
    CONSTRAINT ck_campo_tipo   CHECK (tipo_dato IN ('TEXTO','FECHA','ENTERO','DECIMAL','MONEDA','BOOLEANO','SELECCION_DE_CATALOGO','SELECCION_DE_CARGO','ENUMERACION_FIJA')),
    CONSTRAINT ck_campo_catalogo CHECK (tipo_dato <> 'SELECCION_DE_CATALOGO' OR catalogo_parametrico_id IS NOT NULL),
    CONSTRAINT ck_campo_derivado CHECK (NOT es_derivado OR NOT habilitable_por_solicitud)
);
COMMENT ON TABLE  empleados.campo_empleado IS 'Metadatos que describen los campos de la ficha (RF-EMP-14, DEC-029). Es una de las tres tablas que no proceden de una entidad de dominio (MER §1.1): existe para que el mecanismo de solicitudes opere sobre metadatos y no sobre una lista codificada.';
COMMENT ON COLUMN empleados.campo_empleado.id IS 'Clave primaria técnica.';
COMMENT ON COLUMN empleados.campo_empleado.codigo IS 'Código estable del campo, coincidente con la columna de empleados.empleado cuando el campo se almacena.';
COMMENT ON COLUMN empleados.campo_empleado.nombre IS 'Rótulo mostrado al usuario.';
COMMENT ON COLUMN empleados.campo_empleado.grupo_anexo_d IS 'Grupo del Anexo D que determina la ubicación del campo en el formulario.';
COMMENT ON COLUMN empleados.campo_empleado.tipo_dato IS 'Tipo declarado, base de la validación en servidor. Distingue las tres formas de selección: catálogo administrable, cargo (entidad propia) y enumeración fija de dominio externo.';
COMMENT ON COLUMN empleados.campo_empleado.catalogo_parametrico_id IS 'Catálogo del que toma valores el campo cuando su tipo es SELECCION_DE_CATALOGO.';
COMMENT ON COLUMN empleados.campo_empleado.obligatorio IS 'Si debe estar diligenciado para completar el registro (CU-007 paso 4).';
COMMENT ON COLUMN empleados.campo_empleado.habilitable_por_solicitud IS 'Si puede habilitarse al empleado por solicitud. Falso de forma permanente en identidad_numero (RN-01), correo (RF-USR-01) y los cuatro derivados.';
COMMENT ON COLUMN empleados.campo_empleado.es_derivado IS 'Marca los cuatro campos que la ficha muestra pero no almacena: área, tipo de contrato, fecha de ingreso y edad (RN-21, C11).';
COMMENT ON COLUMN empleados.campo_empleado.orden IS 'Orden de presentación dentro de su grupo.';
-- ============================================================================
-- Esquema seguridad (MER §5) y esquema compartido (cierre de ABIERTO-30)
-- ============================================================================

CREATE TABLE seguridad.cuenta_acceso (
    id                            bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    empleado_id                   bigint       REFERENCES empleados.empleado(id) ON DELETE RESTRICT,
    identificador_acceso          citext       NOT NULL,
    contrasena_hash               varchar(255) NOT NULL,
    rol                           varchar(15)  NOT NULL,
    tipo_cuenta                   varchar(10)  NOT NULL DEFAULT 'PRINCIPAL',
    estado                        varchar(15)  NOT NULL DEFAULT 'HABILITADA',
    cambio_obligatorio_pendiente  boolean      NOT NULL DEFAULT true,
    credencial_inicial_emitida_en timestamptz,
    credencial_inicial_caduca_el  timestamptz,
    intentos_fallidos             smallint     NOT NULL DEFAULT 0,
    bloqueada_hasta               timestamptz,
    primer_ingreso_en             timestamptz,
    CONSTRAINT uq_cuenta_identificador UNIQUE (identificador_acceso),
    CONSTRAINT uq_cuenta_empleado      UNIQUE (empleado_id),
    CONSTRAINT ck_cuenta_rol           CHECK (rol IN ('ADMINISTRADOR','EMPLEADO')),
    CONSTRAINT ck_cuenta_tipo          CHECK (tipo_cuenta IN ('PRINCIPAL','RESPALDO')),
    CONSTRAINT ck_cuenta_estado        CHECK (estado IN ('HABILITADA','DESHABILITADA')),
    -- RF-USR-16: bicondicional, no implicación. La cuenta de respaldo se
    -- aprovisiona SIN empleado asociado y toda cuenta que no sea la de respaldo
    -- pertenece a un empleado. Escribirlo como implicación simple dejaba pasar
    -- una cuenta de respaldo vinculada a un empleado, que es justo lo que
    -- RF-USR-16 prohíbe (sus credenciales las custodia la gerencia, no un
    -- titular con ficha).
    CONSTRAINT ck_cuenta_respaldo      CHECK ((tipo_cuenta = 'RESPALDO') = (empleado_id IS NULL)),
    CONSTRAINT ck_cuenta_intentos      CHECK (intentos_fallidos >= 0),
    CONSTRAINT ck_cuenta_credencial    CHECK ((credencial_inicial_emitida_en IS NULL) = (credencial_inicial_caduca_el IS NULL))
);
COMMENT ON TABLE  seguridad.cuenta_acceso IS 'Cuenta de acceso individual (MER §5.1). Entidad distinta del empleado: el empleado es la entidad de negocio, la cuenta es el medio de acceso. Un empleado puede existir sin cuenta (DEC-017) y la de respaldo existe sin empleado (DEC-025).';
COMMENT ON COLUMN seguridad.cuenta_acceso.id IS 'Clave primaria técnica.';
COMMENT ON COLUMN seguridad.cuenta_acceso.empleado_id IS 'Empleado titular. Nulo SOLO en la cuenta administradora de respaldo, para que el retiro de una persona no arrastre la vía de recuperación del sistema (RF-USR-16, DEC-025).';
COMMENT ON COLUMN seguridad.cuenta_acceso.identificador_acceso IS 'Correo con el que se inicia sesión, único (RF-USR-01, DEC-015). Corregible hasta el primer ingreso; inmutable después (DEC-017, INV-CTA-05).';
COMMENT ON COLUMN seguridad.cuenta_acceso.contrasena_hash IS 'Función de derivación de clave con sal: Argon2id o bcrypt (RF-USR-08). Nunca en claro ni con hash reversible, incluida la credencial inicial.';
COMMENT ON COLUMN seguridad.cuenta_acceso.rol IS 'Rol fijo del sistema (RF-USR-03). Enumeración cerrada: ningún requisito contempla crear roles (CU-006 es de consulta).';
COMMENT ON COLUMN seguridad.cuenta_acceso.tipo_cuenta IS 'PRINCIPAL es la cuenta ordinaria —de empleado o del administrador principal—; RESPALDO es la cuenta sellada de recuperación custodiada por la gerencia (RF-USR-14). El índice único parcial sobre rol ADMINISTRADOR y tipo PRINCIPAL es lo que hace cumplir RN-06.';
COMMENT ON COLUMN seguridad.cuenta_acceso.estado IS 'Deriva del estado del empleado: solo los activos tienen cuenta habilitada (RN-11). Esa invariante cruza dos tablas y se custodia en el dominio, por el evento EmpleadoRetirado.';
COMMENT ON COLUMN seguridad.cuenta_acceso.cambio_obligatorio_pendiente IS 'Mientras está activa, la sesión es restringida y el servidor rechaza toda petición distinta del cambio de contraseña (RN-20, CU-001 FA-01).';
COMMENT ON COLUMN seguridad.cuenta_acceso.credencial_inicial_emitida_en IS 'Emisión o reemisión de la credencial inicial. Se reinicia al corregir el correo (CU-003 FA-01) y al restablecer (CU-130).';
COMMENT ON COLUMN seguridad.cuenta_acceso.credencial_inicial_caduca_el IS 'Caducidad a los treinta días calendario (RF-USR-13, RN-20). Vencida, solo el administrador restablece el acceso.';
COMMENT ON COLUMN seguridad.cuenta_acceso.intentos_fallidos IS 'Contador de fallos consecutivos, reiniciado en cada autenticación exitosa (RF-USR-09).';
COMMENT ON COLUMN seguridad.cuenta_acceso.bloqueada_hasta IS 'Fin del bloqueo temporal. Propuesto: quince minutos tras cinco intentos (RF-USR-09).';
COMMENT ON COLUMN seguridad.cuenta_acceso.primer_ingreso_en IS 'Instante del primer inicio de sesión. Fijado una vez, el correo se vuelve inmutable (INV-CTA-05).';

CREATE UNIQUE INDEX uq_cuenta_admin_principal ON seguridad.cuenta_acceso ((true))
    WHERE rol = 'ADMINISTRADOR' AND tipo_cuenta = 'PRINCIPAL';
CREATE INDEX ix_cuenta_estado ON seguridad.cuenta_acceso (estado);
COMMENT ON INDEX seguridad.uq_cuenta_admin_principal IS 'INV-CTA-08 y RN-06: existe una sola cuenta administradora principal en todo el sistema. Sustituye a una tabla de aprovisionamiento y lo garantiza el motor, no el código.';
COMMENT ON INDEX seguridad.ix_cuenta_estado IS 'Filtro de cuentas habilitadas al encaminar notificaciones (CU-119 paso 2).';

CREATE TABLE seguridad.sesion (
    id                  bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    cuenta_acceso_id    bigint      NOT NULL REFERENCES seguridad.cuenta_acceso(id) ON DELETE RESTRICT,
    token_hash          char(64)    NOT NULL,
    tipo                varchar(15) NOT NULL DEFAULT 'PLENA',
    iniciada_en         timestamptz NOT NULL DEFAULT now(),
    ultima_actividad_en timestamptz NOT NULL DEFAULT now(),
    expira_en           timestamptz NOT NULL,
    direccion_origen    inet,
    CONSTRAINT uq_sesion_token UNIQUE (token_hash),
    CONSTRAINT ck_sesion_tipo  CHECK (tipo IN ('PLENA','RESTRINGIDA'))
);
COMMENT ON TABLE  seguridad.sesion IS 'Sesión ACTIVA de una cuenta (MER §5.2). Solo se conservan las no cerradas: al cerrarse, la fila se elimina y el hecho queda como asiento en compartido.registro_auditoria, que ya lo registra por RN-07. Es la TERCERA excepción al criterio C6, junto a contrasena_anterior y aviso_vencimiento_emitido, y por el mismo motivo: material operativo, no información de negocio.';
COMMENT ON COLUMN seguridad.sesion.id IS 'Clave primaria técnica.';
COMMENT ON COLUMN seguridad.sesion.cuenta_acceso_id IS 'Cuenta titular de la sesión.';
COMMENT ON COLUMN seguridad.sesion.token_hash IS 'Huella SHA-256 del token. Se almacena la huella y no el token, para que leer la tabla no permita suplantar sesiones (Arquitectura.md §6).';
COMMENT ON COLUMN seguridad.sesion.tipo IS 'RESTRINGIDA cuando se abrió con credencial inicial o tras restablecimiento: solo habilita el cambio de contraseña, verificado en el servidor (RN-20).';
COMMENT ON COLUMN seguridad.sesion.iniciada_en IS 'Instante de apertura.';
COMMENT ON COLUMN seguridad.sesion.ultima_actividad_en IS 'Última petición atendida, base del cálculo de expiración.';
COMMENT ON COLUMN seguridad.sesion.expira_en IS 'Expiración por inactividad. Propuesto: treinta minutos (RF-USR-10).';
COMMENT ON COLUMN seguridad.sesion.direccion_origen IS 'IP de origen, insumo de la limitación de tasa.';

CREATE INDEX ix_sesion_cuenta ON seguridad.sesion (cuenta_acceso_id);
COMMENT ON INDEX seguridad.ix_sesion_cuenta IS 'Cierre en cascada de todas las sesiones de una cuenta (CU-002 FA-02, CU-128 paso 8, CU-130 paso 7).';

CREATE TABLE seguridad.token_recuperacion (
    id               bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    cuenta_acceso_id bigint      NOT NULL REFERENCES seguridad.cuenta_acceso(id) ON DELETE RESTRICT,
    token_hash       char(64)    NOT NULL,
    emitido_en       timestamptz NOT NULL DEFAULT now(),
    expira_en        timestamptz NOT NULL,
    usado            boolean     NOT NULL DEFAULT false,
    CONSTRAINT uq_token_recuperacion UNIQUE (token_hash)
);
COMMENT ON TABLE  seguridad.token_recuperacion IS 'Enlaces de recuperación de un solo uso y vigencia limitada (RF-USR-06). Al emitirse uno nuevo, el anterior de la misma cuenta se marca usado (INV-TOK-02).';
COMMENT ON COLUMN seguridad.token_recuperacion.id IS 'Clave primaria técnica.';
COMMENT ON COLUMN seguridad.token_recuperacion.cuenta_acceso_id IS 'Cuenta para la que se emitió el enlace.';
COMMENT ON COLUMN seguridad.token_recuperacion.token_hash IS 'Huella del token. Nunca en claro (Arquitectura.md §6, CU-128 criterio 6).';
COMMENT ON COLUMN seguridad.token_recuperacion.emitido_en IS 'Instante de emisión.';
COMMENT ON COLUMN seguridad.token_recuperacion.expira_en IS 'Caducidad. Propuesto: treinta minutos.';
COMMENT ON COLUMN seguridad.token_recuperacion.usado IS 'Un token usado no funciona por segunda vez.';

CREATE TABLE seguridad.contrasena_anterior (
    id               bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    cuenta_acceso_id bigint       NOT NULL REFERENCES seguridad.cuenta_acceso(id) ON DELETE RESTRICT,
    contrasena_hash  varchar(255) NOT NULL,
    sustituida_en    timestamptz  NOT NULL DEFAULT now()
);
COMMENT ON TABLE  seguridad.contrasena_anterior IS 'Las cinco contraseñas anteriores de cada cuenta (DEC-026, valor del estándar OWASP ASVS). Al añadir la sexta se retira la más antigua: es la PRIMERA excepción al criterio C6 y no contradice RN-19, porque no es información de negocio sino material criptográfico cuya conservación indefinida aumentaría la superficie de exposición sin aportar nada.';
COMMENT ON COLUMN seguridad.contrasena_anterior.id IS 'Clave primaria técnica.';
COMMENT ON COLUMN seguridad.contrasena_anterior.cuenta_acceso_id IS 'Cuenta a la que perteneció la contraseña.';
COMMENT ON COLUMN seguridad.contrasena_anterior.contrasena_hash IS 'Hash de la contraseña retirada. Nunca el valor en claro.';
COMMENT ON COLUMN seguridad.contrasena_anterior.sustituida_en IS 'Instante en que dejó de ser la vigente.';

CREATE INDEX ix_contrasena_anterior_cuenta ON seguridad.contrasena_anterior (cuenta_acceso_id, sustituida_en DESC);
COMMENT ON INDEX seguridad.ix_contrasena_anterior_cuenta IS 'Recupera las cinco últimas contraseñas en la validación de CU-129 paso 5.';

-- ---------------------------------------------------------------------------
-- compartido.registro_auditoria — cierre de ABIERTO-30
-- ---------------------------------------------------------------------------
CREATE TABLE compartido.registro_auditoria (
    id                  bigint GENERATED ALWAYS AS IDENTITY,
    ocurrido_en         timestamptz NOT NULL DEFAULT now(),
    cuenta_acceso_id    bigint      REFERENCES seguridad.cuenta_acceso(id) ON DELETE RESTRICT,
    rol_actor           varchar(15),
    con_cuenta_respaldo boolean     NOT NULL DEFAULT false,
    accion              varchar(60) NOT NULL,
    entidad_tipo        varchar(60),
    entidad_id          bigint,
    empleado_id         bigint      REFERENCES empleados.empleado(id) ON DELETE RESTRICT,
    periodo_laboral_id  bigint      REFERENCES empleados.periodo_laboral(id) ON DELETE RESTRICT,
    valor_anterior      jsonb,
    valor_nuevo         jsonb,
    resultado           varchar(10) NOT NULL,
    motivo              varchar(500),
    origen_cambio       varchar(30),
    direccion_origen    inet,
    CONSTRAINT ck_auditoria_resultado CHECK (resultado IN ('EXITOSO','FALLIDO')),
    CONSTRAINT ck_auditoria_rol       CHECK (rol_actor IS NULL OR rol_actor IN ('ADMINISTRADOR','EMPLEADO')),
    CONSTRAINT ck_auditoria_origen    CHECK (origen_cambio IS NULL OR origen_cambio IN ('ADMINISTRADOR','EMPLEADO_BAJO_SOLICITUD','SISTEMA')),
    CONSTRAINT pk_registro_auditoria  PRIMARY KEY (id, ocurrido_en),
    CONSTRAINT ck_auditoria_accion    CHECK (accion ~ '^[A-Z][A-Z0-9_]*$')
) PARTITION BY RANGE (ocurrido_en);
COMMENT ON TABLE  compartido.registro_auditoria IS 'Bitácora inmutable de accesos y acciones críticas (RN-07, RF-USR-04, RF-EMP-05, Anexo H). Tabla de SOLO INSERCIÓN: el rol de aplicación no recibe UPDATE ni DELETE, porque una auditoría alterable no prueba nada (INV-AUD-01, CU-005). Ningún asiento contiene contraseñas, credenciales ni tokens, en ningún formato. PARTICIONADA POR RANGO de fecha desde el diseño, como recomienda el MER §19: es la tabla de mayor crecimiento y con retención indefinida (DEC-014) particionar después, con la tabla llena y sin poder borrar nada, es considerablemente más caro.';
COMMENT ON COLUMN compartido.registro_auditoria.id IS 'Identificador técnico. La clave primaria es compuesta (id, ocurrido_en) porque PostgreSQL exige que toda clave única de una tabla particionada incluya la columna de particionado. No altera el uso: el identificador sigue siendo único por la secuencia IDENTITY.';
COMMENT ON COLUMN compartido.registro_auditoria.ocurrido_en IS 'Fecha y hora del hecho auditado. Es además la clave de particionado.';
COMMENT ON COLUMN compartido.registro_auditoria.cuenta_acceso_id IS 'Cuenta que ejecutó la acción. Nula en acciones de procesos programados.';
COMMENT ON COLUMN compartido.registro_auditoria.rol_actor IS 'Rol vigente en el momento del hecho, conservado porque el rol podría cambiar después (CU-005).';
COMMENT ON COLUMN compartido.registro_auditoria.con_cuenta_respaldo IS 'Marca diferenciada del acceso con la cuenta administradora de respaldo (RF-USR-14, CU-001 FE-06).';
COMMENT ON COLUMN compartido.registro_auditoria.accion IS 'Acción del catálogo del Anexo H, bajo el patrón OBJETO_VERBO_EN_PARTICIPIO. Criterio de filtro principal de CU-005.';
COMMENT ON COLUMN compartido.registro_auditoria.entidad_tipo IS 'Tipo de la entidad afectada. Referencia POLIMÓRFICA y por tanto sin clave foránea: una FK obligaría a una tabla de auditoría por tabla auditada, o a decenas de columnas nulas. El precio es que la integridad de esa referencia no la garantiza el motor.';
COMMENT ON COLUMN compartido.registro_auditoria.entidad_id IS 'Identificador de la entidad afectada dentro de su tipo.';
COMMENT ON COLUMN compartido.registro_auditoria.empleado_id IS 'Empleado al que se refiere el hecho, para que CU-015 filtre sin recorrer todas las entidades.';
COMMENT ON COLUMN compartido.registro_auditoria.periodo_laboral_id IS 'Periodo laboral del hecho, cuando aplica. Permite que CU-015 FA-01 distinga a qué vínculo pertenece cada registro.';
COMMENT ON COLUMN compartido.registro_auditoria.valor_anterior IS 'Valor previo de los campos modificados. Es lo que permite reconstruir el histórico salarial (DEC-022) y el de ajustes del saldo de vacaciones (CU-045 paso 2) sin duplicar el dato.';
COMMENT ON COLUMN compartido.registro_auditoria.valor_nuevo IS 'Valor resultante de los campos modificados.';
COMMENT ON COLUMN compartido.registro_auditoria.resultado IS 'Desenlace. Los intentos fallidos se auditan igual que los exitosos (CU-001 FE-01).';
COMMENT ON COLUMN compartido.registro_auditoria.motivo IS 'Obligatorio en retiro de vista y en terminación, por exigencia del caso de uso correspondiente.';
COMMENT ON COLUMN compartido.registro_auditoria.origen_cambio IS 'Distingue los cambios del empleado bajo solicitud de los del administrador (CU-014 criterio 3).';
COMMENT ON COLUMN compartido.registro_auditoria.direccion_origen IS 'IP desde la que se ejecutó la acción.';

CREATE TABLE compartido.registro_auditoria_2026 PARTITION OF compartido.registro_auditoria
    FOR VALUES FROM ('2026-01-01') TO ('2027-01-01');
CREATE TABLE compartido.registro_auditoria_2027 PARTITION OF compartido.registro_auditoria
    FOR VALUES FROM ('2027-01-01') TO ('2028-01-01');
CREATE TABLE compartido.registro_auditoria_futuro PARTITION OF compartido.registro_auditoria DEFAULT;
COMMENT ON TABLE compartido.registro_auditoria_2026 IS 'Partición anual. Se crea una por año antes de que comience; la partición por defecto evita que una inserción falle si se olvida.';
COMMENT ON TABLE compartido.registro_auditoria_2027 IS 'Partición anual.';
COMMENT ON TABLE compartido.registro_auditoria_futuro IS 'Partición por defecto: recoge cualquier fila fuera de los rangos declarados, de modo que ninguna inserción de auditoría falle jamás. Que reciba filas es la señal de que falta crear la partición del año.';

CREATE INDEX ix_auditoria_ocurrido ON compartido.registro_auditoria (ocurrido_en DESC);
CREATE INDEX ix_auditoria_entidad  ON compartido.registro_auditoria (entidad_tipo, entidad_id, ocurrido_en DESC);
CREATE INDEX ix_auditoria_cuenta   ON compartido.registro_auditoria (cuenta_acceso_id, ocurrido_en DESC);
CREATE INDEX ix_auditoria_empleado ON compartido.registro_auditoria (empleado_id, ocurrido_en DESC);
CREATE INDEX ix_auditoria_accion   ON compartido.registro_auditoria (accion, ocurrido_en DESC);
COMMENT ON INDEX compartido.ix_auditoria_ocurrido IS 'Vista por defecto de CU-005: los registros más recientes, paginados.';
COMMENT ON INDEX compartido.ix_auditoria_entidad  IS 'Filtro por entidad afectada (CU-005) y trazabilidad por módulo (CU-070).';
COMMENT ON INDEX compartido.ix_auditoria_cuenta   IS 'Filtro por usuario (CU-005 paso 3).';
COMMENT ON INDEX compartido.ix_auditoria_empleado IS 'Historial de auditoría de un empleado (CU-015).';
COMMENT ON INDEX compartido.ix_auditoria_accion   IS 'Filtro por tipo de acción sobre el catálogo del Anexo H.';

-- ---------------------------------------------------------------------------
-- compartido.aviso_vencimiento_emitido — cierre de ABIERTO-30
-- ---------------------------------------------------------------------------
CREATE TABLE compartido.aviso_vencimiento_emitido (
    id            bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    entidad_tipo  varchar(25) NOT NULL,
    entidad_id    bigint      NOT NULL,
    hito_cantidad smallint    NOT NULL,
    hito_unidad   varchar(20) NOT NULL,
    emitido_en    timestamptz NOT NULL DEFAULT now(),
    CONSTRAINT uq_aviso_emitido UNIQUE (entidad_tipo, entidad_id, hito_cantidad, hito_unidad),
    CONSTRAINT ck_aviso_entidad CHECK (entidad_tipo IN ('DOCUMENTO','CONTRATO','EVALUACION_MEDICA','ACTIVIDAD')),
    CONSTRAINT ck_aviso_unidad  CHECK (hito_unidad IN ('DIAS_CALENDARIO','MESES')),
    CONSTRAINT ck_aviso_cantidad CHECK (hito_cantidad > 0)
);
COMMENT ON TABLE  compartido.aviso_vencimiento_emitido IS 'Registro de qué avisos de anticipación ya se emitieron (RF-NOT-07, DEC-028). Impide duplicar avisos y permite recuperar los hitos no procesados tras una interrupción. Corregir una fecha de vencimiento BORRA las filas de esa entidad para que los avisos se recalculen (CU-029 paso 6): es la SEGUNDA excepción al criterio C6, por el mismo motivo que contrasena_anterior — estado operativo, no información de negocio. Reubicada en el esquema compartido al cerrarse ABIERTO-30: sirve a cuatro contextos y no pertenece a ninguno.';
COMMENT ON COLUMN compartido.aviso_vencimiento_emitido.id IS 'Clave primaria técnica.';
COMMENT ON COLUMN compartido.aviso_vencimiento_emitido.entidad_tipo IS 'Tipo del elemento sujeto a vencimiento. Referencia polimórfica sin FK: apunta a cuatro tablas de contextos distintos, y replicarla por contexto duplicaría cuatro veces el mismo motor de vencimientos.';
COMMENT ON COLUMN compartido.aviso_vencimiento_emitido.entidad_id IS 'Identificador del elemento dentro de su tipo.';
COMMENT ON COLUMN compartido.aviso_vencimiento_emitido.hito_cantidad IS 'Cantidad del hito de anticipación cubierto.';
COMMENT ON COLUMN compartido.aviso_vencimiento_emitido.hito_unidad IS 'Unidad del hito. MESES y DIAS_CALENDARIO son aritméticas distintas: el aviso de un mes se calcula sobre el mismo día del mes anterior (RF-NOT-07, DEC-035).';
COMMENT ON COLUMN compartido.aviso_vencimiento_emitido.emitido_en IS 'Instante de emisión del aviso.';
-- ============================================================================
-- Esquema documental (MER §7) y las solicitudes de habilitación (MER §6.6)
-- ============================================================================

CREATE TABLE documental.tipo_documento (
    id             bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    nombre         citext       NOT NULL,
    obligatoriedad varchar(25)  NOT NULL,
    vigencia_referencia varchar(60),
    estado         varchar(15)  NOT NULL DEFAULT 'ACTIVO',
    CONSTRAINT uq_tipo_documento_nombre UNIQUE (nombre),
    CONSTRAINT ck_tipo_documento_oblig  CHECK (obligatoriedad IN ('OBLIGATORIO','OPCIONAL','CONDICIONADO_AL_CARGO')),
    CONSTRAINT ck_tipo_documento_estado CHECK (estado IN ('ACTIVO','DESACTIVADO'))
);
COMMENT ON TABLE  documental.tipo_documento IS 'Catálogo administrable de tipos de documento (RF-DOC-07, CU-020). Mecanismo de extensibilidad de DEC-020: incorporar un documento exigible nuevo no requiere desarrollo. Los tipos se desactivan, nunca se eliminan.';
COMMENT ON COLUMN documental.tipo_documento.id IS 'Clave primaria técnica.';
COMMENT ON COLUMN documental.tipo_documento.nombre IS 'Nombre único e insensible a mayúsculas, para evitar dos categorías equivalentes (CU-020 FE-01).';
COMMENT ON COLUMN documental.tipo_documento.obligatoriedad IS 'Obligatorio, opcional o condicionado al cargo (RF-DOC-02, RN-10).';
COMMENT ON COLUMN documental.tipo_documento.vigencia_referencia IS 'Vigencia habitual del Anexo B, orientativa. NO es configuración: la fecha de vencimiento la digita el administrador al cargar (RF-DOC-03, DEC-013).';
COMMENT ON COLUMN documental.tipo_documento.estado IS 'Desactivar retira el tipo de las cargas nuevas sin ocultar los documentos existentes (CU-020 FA-01).';

CREATE TABLE documental.tipo_documento_cargo (
    tipo_documento_id bigint NOT NULL REFERENCES documental.tipo_documento(id) ON DELETE RESTRICT,
    cargo_id          bigint NOT NULL REFERENCES empleados.cargo(id) ON DELETE RESTRICT,
    PRIMARY KEY (tipo_documento_id, cargo_id)
);
COMMENT ON TABLE  documental.tipo_documento_cargo IS 'Asociación N—N: cargos que exigen un tipo condicionado (RN-10, RF-DOC-02, CU-020 paso 5). Conserva la referencia a cargos desactivados, para que los empleados que aún los tengan asignados mantengan su obligatoriedad (INV-CAR-04, CU-020 FA-03).';
COMMENT ON COLUMN documental.tipo_documento_cargo.tipo_documento_id IS 'Tipo de documento condicionado.';
COMMENT ON COLUMN documental.tipo_documento_cargo.cargo_id IS 'Cargo que exige ese documento.';

CREATE TABLE documental.tipo_documento_formato (
    tipo_documento_id bigint     NOT NULL REFERENCES documental.tipo_documento(id) ON DELETE RESTRICT,
    formato           varchar(6) NOT NULL,
    PRIMARY KEY (tipo_documento_id, formato),
    CONSTRAINT ck_tipo_documento_formato CHECK (formato IN ('PDF','JPG','PNG','DOCX','XLSX'))
);
COMMENT ON TABLE  documental.tipo_documento_formato IS 'Colección: formatos admitidos por cada tipo (RF-DOC-05, DEC-030). El dominio cerrado es una decisión de SEGURIDAD, no de configuración, y el CHECK lo hace incumplible desde la aplicación. PDF es el admitido por defecto en todo tipo nuevo.';
COMMENT ON COLUMN documental.tipo_documento_formato.tipo_documento_id IS 'Tipo de documento.';
COMMENT ON COLUMN documental.tipo_documento_formato.formato IS 'Formato de archivo admitido, de la lista cerrada del sistema.';

CREATE TABLE documental.documento_empleado (
    id                 bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    empleado_id        bigint       NOT NULL REFERENCES empleados.empleado(id) ON DELETE RESTRICT,
    periodo_laboral_id bigint       NOT NULL REFERENCES empleados.periodo_laboral(id) ON DELETE RESTRICT,
    tipo_documento_id  bigint       NOT NULL REFERENCES documental.tipo_documento(id) ON DELETE RESTRICT,
    nombre             varchar(255) NOT NULL,
    tiene_vencimiento  boolean      NOT NULL DEFAULT false,
    fecha_vencimiento  date,
    estado             varchar(20)  NOT NULL DEFAULT 'VIGENTE',
    motivo_retiro      varchar(500),
    CONSTRAINT ck_documento_estado      CHECK (estado IN ('VIGENTE','RETIRADO_DE_VISTA')),
    CONSTRAINT ck_documento_vencimiento CHECK (tiene_vencimiento = (fecha_vencimiento IS NOT NULL)),
    CONSTRAINT ck_documento_retiro      CHECK (estado <> 'RETIRADO_DE_VISTA' OR motivo_retiro IS NOT NULL)
);
COMMENT ON TABLE  documental.documento_empleado IS 'Documento del empleado, perteneciente a un periodo laboral (RF-DOC-01, criterio C7). SIN estado VENCIDO (DEC-031): esa condición se calcula comparando la fecha de vencimiento con la actual. El archivo no está aquí: cada carga produce una versión (criterio C5).';
COMMENT ON COLUMN documental.documento_empleado.id IS 'Clave primaria técnica.';
COMMENT ON COLUMN documental.documento_empleado.empleado_id IS 'Empleado titular, desnormalizado desde el periodo para evitar una unión en las consultas de la ficha.';
COMMENT ON COLUMN documental.documento_empleado.periodo_laboral_id IS 'Periodo laboral al que pertenece. Es lo que permite archivar filtrando en vez de recorrer y marcar (criterio C7, DEC-023).';
COMMENT ON COLUMN documental.documento_empleado.tipo_documento_id IS 'Tipo del catálogo administrable.';
COMMENT ON COLUMN documental.documento_empleado.nombre IS 'Nombre digitado por quien carga (RF-DOC-03).';
COMMENT ON COLUMN documental.documento_empleado.tiene_vencimiento IS 'Indicador marcado por el administrador. Sin la marca el documento es permanente y no genera alertas (RF-DOC-03, CU-021 FA-02).';
COMMENT ON COLUMN documental.documento_empleado.fecha_vencimiento IS 'Fecha digitada por el administrador; el sistema no la deriva (DEC-013). Corregible sin recargar el archivo (RF-DOC-08, CU-029). INV-DOC-04 la liga al indicador.';
COMMENT ON COLUMN documental.documento_empleado.estado IS 'VIGENTE o RETIRADO_DE_VISTA. Retirar es eliminación lógica: el archivo, sus versiones y su auditoría se conservan (CU-026, RN-19).';
COMMENT ON COLUMN documental.documento_empleado.motivo_retiro IS 'Obligatorio al retirar de la vista, por restricción CHECK (CU-026 paso 3).';

CREATE UNIQUE INDEX uq_documento_tipo_vigente ON documental.documento_empleado (periodo_laboral_id, tipo_documento_id) WHERE estado = 'VIGENTE';
CREATE INDEX ix_documento_periodo_tipo ON documental.documento_empleado (periodo_laboral_id, tipo_documento_id);
CREATE INDEX ix_documento_vencimiento  ON documental.documento_empleado (fecha_vencimiento) WHERE tiene_vencimiento AND estado = 'VIGENTE';
COMMENT ON INDEX documental.uq_documento_tipo_vigente IS 'Un solo documento vigente por tipo y periodo: cargar otro del mismo tipo genera una versión, no un documento nuevo (CU-021 FA-01).';
COMMENT ON INDEX documental.ix_documento_periodo_tipo IS 'Ficha del empleado y verificación de obligatoriedad (MER §19).';
COMMENT ON INDEX documental.ix_documento_vencimiento IS 'Recorrido diario del motor de vencimientos (CU-030). Parcial: los permanentes y los retirados no participan.';

CREATE TABLE documental.version_documento (
    id                        bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    documento_empleado_id     bigint       NOT NULL REFERENCES documental.documento_empleado(id) ON DELETE RESTRICT,
    numero                    smallint     NOT NULL,
    archivo_ruta              varchar(512) NOT NULL,
    archivo_nombre_original   varchar(255) NOT NULL,
    archivo_formato           varchar(6)   NOT NULL,
    archivo_tamano_bytes      bigint       NOT NULL,
    archivo_hash              char(64)     NOT NULL,
    fecha_carga               timestamptz  NOT NULL DEFAULT now(),
    cargado_por               bigint       REFERENCES seguridad.cuenta_acceso(id) ON DELETE RESTRICT,
    origen                    varchar(30)  NOT NULL,
    solicitud_habilitacion_id bigint,
    vigente                   boolean      NOT NULL DEFAULT true,
    CONSTRAINT uq_version_documento UNIQUE (documento_empleado_id, numero),
    CONSTRAINT ck_version_numero    CHECK (numero >= 1),
    CONSTRAINT ck_version_origen    CHECK (origen IN ('ADMINISTRADOR','EMPLEADO_BAJO_SOLICITUD')),
    CONSTRAINT ck_version_formato   CHECK (archivo_formato IN ('PDF','JPG','PNG','DOCX','XLSX')),
    CONSTRAINT ck_version_tamano    CHECK (archivo_tamano_bytes > 0),
    CONSTRAINT ck_version_hash      CHECK (archivo_hash ~ '^[0-9a-f]{64}$')
);
COMMENT ON TABLE  documental.version_documento IS 'Versiones históricas de un documento (RF-DOC-06). Reemplazar nunca sobrescribe (CU-028). El objeto de valor ArchivoAlmacenado se embebe como columnas con prefijo archivo_ (criterio C9): el binario vive en el almacenamiento de objetos y eliminar la referencia no lo borra (RN-19).';
COMMENT ON COLUMN documental.version_documento.id IS 'Clave primaria técnica.';
COMMENT ON COLUMN documental.version_documento.documento_empleado_id IS 'Documento al que pertenece la versión (criterio C5: el hijo referencia a la raíz).';
COMMENT ON COLUMN documental.version_documento.numero IS 'Consecutivo de la versión dentro del documento, desde 1.';
COMMENT ON COLUMN documental.version_documento.archivo_ruta IS 'Clave del objeto en el almacenamiento compatible con S3 (DEC-041, DEC-042).';
COMMENT ON COLUMN documental.version_documento.archivo_nombre_original IS 'Nombre con el que se cargó, conservado para la descarga.';
COMMENT ON COLUMN documental.version_documento.archivo_formato IS 'Formato validado contra la lista cerrada inspeccionando el contenido real, no la extensión (Arquitectura.md §6, DEC-030).';
COMMENT ON COLUMN documental.version_documento.archivo_tamano_bytes IS 'Tamaño en bytes, positivo.';
COMMENT ON COLUMN documental.version_documento.archivo_hash IS 'Huella SHA-256 para verificar integridad.';
COMMENT ON COLUMN documental.version_documento.fecha_carga IS 'Instante de la carga. Excepción deliberada al criterio C8: CU-028 lo MUESTRA al consultar versiones, de modo que es dato de negocio y no de traza.';
COMMENT ON COLUMN documental.version_documento.cargado_por IS 'Cuenta que efectuó la carga. Excepción deliberada al criterio C8, por el mismo motivo.';
COMMENT ON COLUMN documental.version_documento.origen IS 'Administrador o empleado bajo solicitud. La auditoría debe distinguirlos (CU-023 criterio 3).';
COMMENT ON COLUMN documental.version_documento.solicitud_habilitacion_id IS 'Solicitud que habilitó la carga, cuando el origen fue el empleado.';
COMMENT ON COLUMN documental.version_documento.vigente IS 'Marca la versión actual (INV-DOC-02).';

CREATE UNIQUE INDEX uq_version_documento_vigente ON documental.version_documento (documento_empleado_id) WHERE vigente;
COMMENT ON INDEX documental.uq_version_documento_vigente IS 'INV-DOC-02: exactamente una versión vigente por documento.';

-- ---------------------------------------------------------------------------
-- empleados.solicitud_habilitacion y solicitud_campo (MER §6.6)
-- ---------------------------------------------------------------------------
CREATE TABLE empleados.solicitud_habilitacion (
    id                 bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    empleado_id        bigint       NOT NULL REFERENCES empleados.empleado(id) ON DELETE RESTRICT,
    periodo_laboral_id bigint       NOT NULL REFERENCES empleados.periodo_laboral(id) ON DELETE RESTRICT,
    tipo               varchar(30)  NOT NULL,
    origen             varchar(15)  NOT NULL,
    estado             varchar(25)  NOT NULL,
    tipo_documento_id  bigint       REFERENCES documental.tipo_documento(id) ON DELETE RESTRICT,
    observacion        varchar(500),
    motivo_empleado    varchar(500),
    motivo_resolucion  varchar(500),
    creada_en          timestamptz  NOT NULL DEFAULT now(),
    resuelta_en        timestamptz,
    atendida_en        timestamptz,
    CONSTRAINT ck_solicitud_tipo   CHECK (tipo IN ('ACTUALIZACION_DE_DATOS','CARGA_DE_DOCUMENTO')),
    CONSTRAINT ck_solicitud_origen CHECK (origen IN ('ADMINISTRADOR','EMPLEADO')),
    CONSTRAINT ck_solicitud_estado CHECK (estado IN ('PENDIENTE_DE_APROBACION','VIGENTE','ATENDIDA','RECHAZADA','CANCELADA_POR_RETIRO')),
    CONSTRAINT ck_solicitud_documento CHECK ((tipo = 'CARGA_DE_DOCUMENTO') = (tipo_documento_id IS NOT NULL)),
    CONSTRAINT ck_solicitud_origen_estado CHECK (origen = 'EMPLEADO' OR estado <> 'PENDIENTE_DE_APROBACION')
);
COMMENT ON TABLE  empleados.solicitud_habilitacion IS 'Solicitud que habilita temporalmente al empleado para una acción que por defecto le está vedada (RN-02, RN-05). UNA SOLA entidad parametrizada por tipo, no una por módulo: DEC-037 confirmó que era la frontera correcta al encajar un tercer caso sin rediseño, y DEC-039 la devolvió a dos tipos al retirar el acceso del empleado a las bibliotecas. Ninguna solicitud se elimina, cualquiera sea su desenlace (RN-19).';
COMMENT ON COLUMN empleados.solicitud_habilitacion.id IS 'Clave primaria técnica.';
COMMENT ON COLUMN empleados.solicitud_habilitacion.empleado_id IS 'Empleado habilitado por la solicitud.';
COMMENT ON COLUMN empleados.solicitud_habilitacion.periodo_laboral_id IS 'Periodo laboral al que pertenece (criterio C7).';
COMMENT ON COLUMN empleados.solicitud_habilitacion.tipo IS 'Actualización de datos (CU-011 a CU-014) o carga de documento (CU-022 a CU-025).';
COMMENT ON COLUMN empleados.solicitud_habilitacion.origen IS 'Si la generó el administrador o la inició el empleado y requiere aprobación.';
COMMENT ON COLUMN empleados.solicitud_habilitacion.estado IS 'Una solicitud del administrador nace VIGENTE; una del empleado nace PENDIENTE_DE_APROBACION. CANCELADA_POR_RETIRO es terminal y automático (RN-14).';
COMMENT ON COLUMN empleados.solicitud_habilitacion.tipo_documento_id IS 'Único tipo que la solicitud habilita, cuando es de carga. Clave foránea hacia el contexto documental: es la única dependencia inversa del modelo y se admite por ser una referencia de solo lectura a un catálogo. Una petición que cargue otro tipo se rechaza en el servidor (CU-023 FE-03).';
COMMENT ON COLUMN empleados.solicitud_habilitacion.observacion IS 'Observación del administrador dirigida al empleado.';
COMMENT ON COLUMN empleados.solicitud_habilitacion.motivo_empleado IS 'Motivo descrito por el empleado al iniciarla (CU-012, CU-024).';
COMMENT ON COLUMN empleados.solicitud_habilitacion.motivo_resolucion IS 'Motivo del rechazo, conservado y consultable (CU-013 criterio 2).';
COMMENT ON COLUMN empleados.solicitud_habilitacion.creada_en IS 'Instante de creación.';
COMMENT ON COLUMN empleados.solicitud_habilitacion.resuelta_en IS 'Instante de la aprobación o el rechazo.';
COMMENT ON COLUMN empleados.solicitud_habilitacion.atendida_en IS 'Instante en que el empleado ejecutó la acción y la solicitud se cerró.';

CREATE INDEX ix_solicitud_en_curso ON empleados.solicitud_habilitacion (empleado_id, tipo)
    WHERE estado IN ('VIGENTE','PENDIENTE_DE_APROBACION');
COMMENT ON INDEX empleados.ix_solicitud_en_curso IS 'Detección de solicitudes duplicadas (CU-011 FE-01, CU-022 FE-01) y cancelación en cascada del retiro (RN-14).';

CREATE TABLE empleados.solicitud_campo (
    solicitud_habilitacion_id bigint NOT NULL REFERENCES empleados.solicitud_habilitacion(id) ON DELETE RESTRICT,
    campo_empleado_id         bigint NOT NULL REFERENCES empleados.campo_empleado(id) ON DELETE RESTRICT,
    PRIMARY KEY (solicitud_habilitacion_id, campo_empleado_id)
);
COMMENT ON TABLE  empleados.solicitud_campo IS 'Colección: el alcance de una solicitud de actualización de datos. Verificar en el servidor que una petición no altera un campo fuera de esta tabla es lo que hace cumplible INV-SOL-03 (CU-014 FE-02), en lugar de confiar en que la interfaz no lo ofrezca.';
COMMENT ON COLUMN empleados.solicitud_campo.solicitud_habilitacion_id IS 'Solicitud que habilita el campo.';
COMMENT ON COLUMN empleados.solicitud_campo.campo_empleado_id IS 'Campo habilitado, del catálogo de metadatos (RF-EMP-14).';

ALTER TABLE documental.version_documento
    ADD CONSTRAINT fk_version_solicitud FOREIGN KEY (solicitud_habilitacion_id)
    REFERENCES empleados.solicitud_habilitacion(id) ON DELETE RESTRICT;
-- ============================================================================
-- Esquema contratos (MER §8) y esquema novedades (MER §9)
-- ============================================================================

CREATE TABLE contratos.plantilla_contrato (
    id                      bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    nombre                  varchar(160) NOT NULL,
    tipo_contrato_aplicable varchar(40)  NOT NULL,
    estado                  varchar(15)  NOT NULL DEFAULT 'ACTIVO',
    CONSTRAINT uq_plantilla_nombre UNIQUE (nombre),
    CONSTRAINT ck_plantilla_estado CHECK (estado IN ('ACTIVO','DESACTIVADO')),
    CONSTRAINT ck_plantilla_tipo   CHECK (tipo_contrato_aplicable IN (
        'TERMINO_FIJO_TIEMPO_PARCIAL','TERMINO_FIJO_PRESENCIAL','TERMINO_FIJO_INFERIOR_A_UN_ANO',
        'TERMINO_INDEFINIDO_TIEMPO_PARCIAL','TERMINO_INDEFINIDO','OCASIONAL_ACCIDENTAL_TRANSITORIO'))
);
COMMENT ON TABLE  contratos.plantilla_contrato IS 'Plantilla con la que se generan los documentos de contrato (RF-CON-04, CU-036). Se desactiva, nunca se elimina (RN-19).';
COMMENT ON COLUMN contratos.plantilla_contrato.id IS 'Clave primaria técnica.';
COMMENT ON COLUMN contratos.plantilla_contrato.nombre IS 'Nombre único de la plantilla.';
COMMENT ON COLUMN contratos.plantilla_contrato.tipo_contrato_aplicable IS 'Tipo del Anexo A al que aplica. Determina qué plantillas ofrece CU-034 paso 2.';
COMMENT ON COLUMN contratos.plantilla_contrato.estado IS 'Desactivar la retira de la generación sin afectar los documentos ya producidos con ella.';

CREATE TABLE contratos.version_plantilla (
    id                      bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    plantilla_contrato_id   bigint       NOT NULL REFERENCES contratos.plantilla_contrato(id) ON DELETE RESTRICT,
    numero                  smallint     NOT NULL,
    archivo_ruta            varchar(512) NOT NULL,
    archivo_nombre_original varchar(255) NOT NULL,
    archivo_formato         varchar(6)   NOT NULL,
    archivo_tamano_bytes    bigint       NOT NULL,
    archivo_hash            char(64)     NOT NULL,
    creada_en               timestamptz  NOT NULL DEFAULT now(),
    vigente                 boolean      NOT NULL DEFAULT true,
    CONSTRAINT uq_version_plantilla UNIQUE (plantilla_contrato_id, numero),
    CONSTRAINT ck_version_plantilla_numero  CHECK (numero >= 1),
    CONSTRAINT ck_version_plantilla_formato CHECK (archivo_formato IN ('PDF','DOCX')),
    CONSTRAINT ck_version_plantilla_tamano  CHECK (archivo_tamano_bytes > 0)
);
COMMENT ON TABLE  contratos.version_plantilla IS 'Versiones de una plantilla. Conservarlas es lo que hace que un contrato generado en el pasado siga siendo trazable a la plantilla exacta que lo produjo (CU-036 FA-02).';
COMMENT ON COLUMN contratos.version_plantilla.id IS 'Clave primaria técnica.';
COMMENT ON COLUMN contratos.version_plantilla.plantilla_contrato_id IS 'Plantilla a la que pertenece la versión.';
COMMENT ON COLUMN contratos.version_plantilla.numero IS 'Consecutivo de la versión, desde 1.';
COMMENT ON COLUMN contratos.version_plantilla.archivo_ruta IS 'Clave del objeto en el almacenamiento (criterio C9).';
COMMENT ON COLUMN contratos.version_plantilla.archivo_nombre_original IS 'Nombre original del archivo de plantilla.';
COMMENT ON COLUMN contratos.version_plantilla.archivo_formato IS 'PDF o DOCX: una plantilla de contrato no admite otros formatos.';
COMMENT ON COLUMN contratos.version_plantilla.archivo_tamano_bytes IS 'Tamaño en bytes.';
COMMENT ON COLUMN contratos.version_plantilla.archivo_hash IS 'Huella SHA-256.';
COMMENT ON COLUMN contratos.version_plantilla.creada_en IS 'Instante de creación de la versión.';
COMMENT ON COLUMN contratos.version_plantilla.vigente IS 'Versión que se ofrece al generar documentos nuevos.';

CREATE UNIQUE INDEX uq_version_plantilla_vigente ON contratos.version_plantilla (plantilla_contrato_id) WHERE vigente;
COMMENT ON INDEX contratos.uq_version_plantilla_vigente IS 'Una sola versión vigente por plantilla.';

CREATE TABLE contratos.campo_variable_plantilla (
    version_plantilla_id bigint      NOT NULL REFERENCES contratos.version_plantilla(id) ON DELETE RESTRICT,
    codigo_campo         varchar(60) NOT NULL,
    origen               varchar(15) NOT NULL,
    PRIMARY KEY (version_plantilla_id, codigo_campo),
    CONSTRAINT ck_campo_variable_origen CHECK (origen IN ('EMPLEADO','CONTRATO'))
);
COMMENT ON TABLE  contratos.campo_variable_plantilla IS 'Colección: campos variables que una versión de plantilla espera. Es lo que permite validar ANTES de guardar que los campos existen, en lugar de aceptar una plantilla que fallaría al generarse (INV-PLA-01, CU-036 FE-01).';
COMMENT ON COLUMN contratos.campo_variable_plantilla.version_plantilla_id IS 'Versión de plantilla que declara el campo.';
COMMENT ON COLUMN contratos.campo_variable_plantilla.codigo_campo IS 'Código del campo esperado. Si el origen es EMPLEADO se valida contra empleados.campo_empleado; si es CONTRATO, contra las columnas de contrato.';
COMMENT ON COLUMN contratos.campo_variable_plantilla.origen IS 'Si el valor proviene de la ficha del empleado o del propio contrato.';

CREATE TABLE contratos.contrato (
    id                         bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    empleado_id                bigint       NOT NULL REFERENCES empleados.empleado(id) ON DELETE RESTRICT,
    periodo_laboral_id         bigint       NOT NULL REFERENCES empleados.periodo_laboral(id) ON DELETE RESTRICT,
    tipo                       varchar(40)  NOT NULL,
    cargo_id                   bigint       NOT NULL REFERENCES empleados.cargo(id) ON DELETE RESTRICT,
    area_dependencia           varchar(120) NOT NULL,
    fecha_inicio               date         NOT NULL,
    tiene_vencimiento          boolean      NOT NULL,
    fecha_terminacion          date,
    estado                     varchar(30)  NOT NULL DEFAULT 'VIGENTE',
    motivo_terminacion         varchar(30),
    fecha_terminacion_efectiva date,
    contrato_anterior_id       bigint       REFERENCES contratos.contrato(id) ON DELETE RESTRICT,
    pendiente_de_firma         boolean      NOT NULL DEFAULT false,
    vigencia                   daterange    GENERATED ALWAYS AS
        (daterange(fecha_inicio, COALESCE(fecha_terminacion, 'infinity'::date), '[]')) STORED,
    CONSTRAINT ck_contrato_tipo CHECK (tipo IN (
        'TERMINO_FIJO_TIEMPO_PARCIAL','TERMINO_FIJO_PRESENCIAL','TERMINO_FIJO_INFERIOR_A_UN_ANO',
        'TERMINO_INDEFINIDO_TIEMPO_PARCIAL','TERMINO_INDEFINIDO','OCASIONAL_ACCIDENTAL_TRANSITORIO')),
    CONSTRAINT ck_contrato_estado CHECK (estado IN ('VIGENTE','TERMINADO','TERMINADO_POR_RENOVACION')),
    CONSTRAINT ck_contrato_motivo CHECK (motivo_terminacion IS NULL OR motivo_terminacion IN
        ('VENCIMIENTO_DEL_PLAZO','MUTUO_ACUERDO','CAMBIO_DE_MODALIDAD','RENOVACION','RETIRO_DEL_EMPLEADO','OTRO')),
    CONSTRAINT ck_contrato_vencimiento CHECK (tiene_vencimiento = (fecha_terminacion IS NOT NULL)),
    CONSTRAINT ck_contrato_fechas      CHECK (fecha_terminacion IS NULL OR fecha_terminacion >= fecha_inicio),
    CONSTRAINT ck_contrato_efectiva    CHECK (fecha_terminacion_efectiva IS NULL OR fecha_terminacion_efectiva >= fecha_inicio),
    CONSTRAINT ck_contrato_terminacion CHECK ((estado = 'VIGENTE') = (fecha_terminacion_efectiva IS NULL AND motivo_terminacion IS NULL)),
    CONSTRAINT ck_contrato_indefinido  CHECK (tipo NOT IN ('TERMINO_INDEFINIDO','TERMINO_INDEFINIDO_TIEMPO_PARCIAL') OR NOT tiene_vencimiento),
    CONSTRAINT ck_contrato_fijo        CHECK (tipo NOT IN ('TERMINO_FIJO_TIEMPO_PARCIAL','TERMINO_FIJO_PRESENCIAL','TERMINO_FIJO_INFERIOR_A_UN_ANO','OCASIONAL_ACCIDENTAL_TRANSITORIO') OR tiene_vencimiento),
    CONSTRAINT ck_contrato_autoref     CHECK (contrato_anterior_id IS NULL OR contrato_anterior_id <> id),
    CONSTRAINT ex_contrato_sin_traslape EXCLUDE USING gist (periodo_laboral_id WITH =, vigencia WITH &&) WHERE (estado = 'VIGENTE')
);
COMMENT ON TABLE  contratos.contrato IS 'Contrato laboral dentro de un periodo laboral. Los contratos nunca se sobrescriben ni se eliminan: renovar crea un registro enlazado al anterior (RN-03, DEC-002). SIN estado VENCIDO (DEC-031): un contrato cuya fecha pasó se muestra como vencido pero conserva su estado vigente hasta que el administrador registre expresamente su terminación o renovación.';
COMMENT ON COLUMN contratos.contrato.id IS 'Clave primaria técnica.';
COMMENT ON COLUMN contratos.contrato.empleado_id IS 'Empleado titular del contrato.';
COMMENT ON COLUMN contratos.contrato.periodo_laboral_id IS 'Periodo laboral al que pertenece (criterio C7).';
COMMENT ON COLUMN contratos.contrato.tipo IS 'Modalidad del Anexo A. Origen del campo derivado «tipo de contrato» de la ficha (RN-21).';
COMMENT ON COLUMN contratos.contrato.cargo_id IS 'Cargo desempeñado bajo este contrato (RF-CON-05). Conservarlo permite que el historial refleje la progresión aunque el cargo del empleado cambie.';
COMMENT ON COLUMN contratos.contrato.area_dependencia IS 'Área CONGELADA del cargo en el momento de la firma. Es la ÚNICA duplicación deliberada del modelo y RF-CON-05 la exige: reorganizar un cargo no debe reescribir el pasado. No contradice RN-21 porque no es una copia sincronizada sino un valor histórico.';
COMMENT ON COLUMN contratos.contrato.fecha_inicio IS 'Inicio de la vigencia contractual.';
COMMENT ON COLUMN contratos.contrato.tiene_vencimiento IS 'Indicador de contrato con plazo. Ligado por CHECK al tipo: los indefinidos no lo llevan y los de término fijo sí, porque sin fecha de fin no podrían alertar su vencimiento (CU-031 FE-04).';
COMMENT ON COLUMN contratos.contrato.fecha_terminacion IS 'Fecha de terminación pactada. Nula y prohibida en los indefinidos.';
COMMENT ON COLUMN contratos.contrato.estado IS 'VIGENTE, TERMINADO o TERMINADO_POR_RENOVACION.';
COMMENT ON COLUMN contratos.contrato.motivo_terminacion IS 'Motivo exigido al registrar la terminación (CU-038 paso 2): sin él, un vínculo contractual quedaría cerrado sin causa documentada.';
COMMENT ON COLUMN contratos.contrato.fecha_terminacion_efectiva IS 'Fecha real del registro de terminación.';
COMMENT ON COLUMN contratos.contrato.contrato_anterior_id IS 'Autorreferencia al contrato renovado (RN-03, DEC-002). Solo en renovaciones de CU-032: una terminación seguida de otro contrato NO se enlaza, porque son dos vínculos distintos (CU-038 FA-01).';
COMMENT ON COLUMN contratos.contrato.pendiente_de_firma IS 'Indicador de documento en circulación. Se almacena en lugar de derivarse de firma.solicitud_firma para no invertir la dependencia entre contextos: firma depende de contratos, no al revés (Arquitectura.md §3). Lo mantiene el suscriptor del evento de firma.';
COMMENT ON COLUMN contratos.contrato.vigencia IS 'Rango de fechas calculado por la base de datos a partir de fecha_inicio y fecha_terminacion. No es digitable ni una copia: existe solo para sostener la restricción de no traslape.';

COMMENT ON CONSTRAINT ex_contrato_sin_traslape ON contratos.contrato IS 'INV-CON-02: impide dos contratos vigentes traslapados en el mismo periodo laboral (CU-031 FE-01). El MER la dejó fuera de la base de datos por no ser portable entre motores, señalándola como «el punto del modelo donde una implementación concurrente puede fallar en silencio». Cerrado el motor en PostgreSQL (DEC-041), la portabilidad deja de ser una restricción y la invariante pasa a garantizarla el motor.';

CREATE INDEX ix_contrato_periodo_estado ON contratos.contrato (periodo_laboral_id, estado);
CREATE INDEX ix_contrato_vencimiento    ON contratos.contrato (fecha_terminacion) WHERE estado = 'VIGENTE' AND tiene_vencimiento;
CREATE INDEX ix_contrato_empleado       ON contratos.contrato (empleado_id, fecha_inicio DESC);
COMMENT ON INDEX contratos.ix_contrato_periodo_estado IS 'Contrato vigente e historial (MER §19).';
COMMENT ON INDEX contratos.ix_contrato_vencimiento IS 'Recorrido diario del motor de vencimientos (CU-037). Parcial: indefinidos y terminados no participan.';
COMMENT ON INDEX contratos.ix_contrato_empleado IS 'Historial contractual en orden cronológico (CU-033).';

CREATE TABLE contratos.documento_contrato (
    id                      bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    contrato_id             bigint       NOT NULL REFERENCES contratos.contrato(id) ON DELETE RESTRICT,
    numero                  smallint     NOT NULL,
    version_plantilla_id    bigint       NOT NULL REFERENCES contratos.version_plantilla(id) ON DELETE RESTRICT,
    archivo_ruta            varchar(512) NOT NULL,
    archivo_nombre_original varchar(255) NOT NULL,
    archivo_formato         varchar(6)   NOT NULL,
    archivo_tamano_bytes    bigint       NOT NULL,
    archivo_hash            char(64)     NOT NULL,
    generado_en             timestamptz  NOT NULL DEFAULT now(),
    generado_por            bigint       REFERENCES seguridad.cuenta_acceso(id) ON DELETE RESTRICT,
    vigente                 boolean      NOT NULL DEFAULT true,
    CONSTRAINT uq_documento_contrato UNIQUE (contrato_id, numero),
    CONSTRAINT ck_documento_contrato_numero  CHECK (numero >= 1),
    CONSTRAINT ck_documento_contrato_formato CHECK (archivo_formato IN ('PDF','DOCX'))
);
COMMENT ON TABLE  contratos.documento_contrato IS 'Documento del contrato generado a partir de una versión de plantilla (RF-CON-04, CU-034). Regenerarlo produce una versión nueva y conserva la anterior (RN-19).';
COMMENT ON COLUMN contratos.documento_contrato.id IS 'Clave primaria técnica.';
COMMENT ON COLUMN contratos.documento_contrato.contrato_id IS 'Contrato al que corresponde.';
COMMENT ON COLUMN contratos.documento_contrato.numero IS 'Consecutivo de generación para ese contrato.';
COMMENT ON COLUMN contratos.documento_contrato.version_plantilla_id IS 'Versión exacta de la plantilla que lo produjo, no solo la plantilla: es lo que lo hace trazable.';
COMMENT ON COLUMN contratos.documento_contrato.archivo_ruta IS 'Clave del objeto en el almacenamiento (criterio C9).';
COMMENT ON COLUMN contratos.documento_contrato.archivo_nombre_original IS 'Nombre del archivo generado.';
COMMENT ON COLUMN contratos.documento_contrato.archivo_formato IS 'PDF o DOCX.';
COMMENT ON COLUMN contratos.documento_contrato.archivo_tamano_bytes IS 'Tamaño en bytes.';
COMMENT ON COLUMN contratos.documento_contrato.archivo_hash IS 'Huella SHA-256.';
COMMENT ON COLUMN contratos.documento_contrato.generado_en IS 'Instante de la generación.';
COMMENT ON COLUMN contratos.documento_contrato.generado_por IS 'Cuenta administradora que solicitó la generación.';
COMMENT ON COLUMN contratos.documento_contrato.vigente IS 'Marca el documento actual del contrato.';

CREATE UNIQUE INDEX uq_documento_contrato_vigente ON contratos.documento_contrato (contrato_id) WHERE vigente;
COMMENT ON INDEX contratos.uq_documento_contrato_vigente IS 'Un solo documento vigente por contrato; las regeneraciones anteriores se conservan.';

-- ---------------------------------------------------------------------------
-- Esquema novedades (MER §9)
-- ---------------------------------------------------------------------------
CREATE TABLE novedades.novedad_ausentismo (
    id                 bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    empleado_id        bigint       NOT NULL REFERENCES empleados.empleado(id) ON DELETE RESTRICT,
    periodo_laboral_id bigint       NOT NULL REFERENCES empleados.periodo_laboral(id) ON DELETE RESTRICT,
    tipo               varchar(35)  NOT NULL,
    fecha_inicio       date         NOT NULL,
    fecha_fin          date         NOT NULL,
    dias_habiles       numeric(6,1),
    dias_totales       numeric(6,1),
    motivo             varchar(1000),
    remunerada         boolean      NOT NULL DEFAULT true,
    codigo_enfermedad  bytea,
    entidad_expedidora varchar(160),
    estado             varchar(25)  NOT NULL DEFAULT 'APROBADA',
    origen             varchar(25)  NOT NULL DEFAULT 'ADMINISTRADOR',
    motivo_resolucion  varchar(500),
    creada_en          timestamptz  NOT NULL DEFAULT now(),
    periodo            daterange    GENERATED ALWAYS AS (daterange(fecha_inicio, fecha_fin, '[]')) STORED,
    CONSTRAINT ck_novedad_tipo CHECK (tipo IN (
        'VACACIONES','PERMISO','LICENCIA_DE_MATERNIDAD','LICENCIA_DE_PATERNIDAD','LICENCIA_DE_LUTO',
        'LICENCIA_DE_CALAMIDAD_DOMESTICA','INCAPACIDAD_DE_ORIGEN_COMUN','AUSENCIA_INJUSTIFICADA',
        'EVENTO_CAPACITACION','ACCIDENTE_DE_TRABAJO','ENFERMEDAD_LABORAL')),
    CONSTRAINT ck_novedad_estado CHECK (estado IN ('PENDIENTE','APROBADA','RECHAZADA','CANCELADA_POR_RETIRO')),
    CONSTRAINT ck_novedad_origen CHECK (origen IN ('ADMINISTRADOR','SOLICITUD_EMPLEADO')),
    CONSTRAINT ck_novedad_fechas CHECK (fecha_fin >= fecha_inicio),
    CONSTRAINT ck_novedad_dias   CHECK ((dias_habiles IS NULL OR dias_habiles > 0) AND (dias_totales IS NULL OR dias_totales > 0)),
    CONSTRAINT ck_novedad_dias_aprobada CHECK (estado <> 'APROBADA' OR (dias_habiles IS NOT NULL AND dias_totales IS NOT NULL))
);
COMMENT ON TABLE  novedades.novedad_ausentismo IS 'Novedad de ausentismo del Anexo E. UNA SOLA ENTIDAD con máquina de estados (DEC-032): la solicitud radicada por el empleado y la novedad registrada por el administrador son la misma fila en distinto estado. Coincide con la §9 del documento de requisitos, cumple RF-AUS-09 sin unir dos tablas y evita duplicar tipo, fechas y empleado en dos registros.';
COMMENT ON COLUMN novedades.novedad_ausentismo.id IS 'Clave primaria técnica.';
COMMENT ON COLUMN novedades.novedad_ausentismo.empleado_id IS 'Empleado al que corresponde, confirmado visualmente por nombre antes de guardar (CU-042).';
COMMENT ON COLUMN novedades.novedad_ausentismo.periodo_laboral_id IS 'Periodo laboral al que pertenece (criterio C7).';
COMMENT ON COLUMN novedades.novedad_ausentismo.tipo IS 'Tipo del Anexo E. AUSENCIA_INJUSTIFICADA es siempre de registro manual: el sistema nunca la infiere de la falta de marcación (RN-18).';
COMMENT ON COLUMN novedades.novedad_ausentismo.fecha_inicio IS 'Primer día cubierto.';
COMMENT ON COLUMN novedades.novedad_ausentismo.fecha_fin IS 'Último día cubierto (CU-040 FE-02).';
COMMENT ON COLUMN novedades.novedad_ausentismo.dias_habiles IS 'DIGITADO por el administrador (RN-12). Nulo mientras la novedad está pendiente: al radicar, el empleado no digita días. Ninguna restricción los relaciona con el rango de fechas, porque RN-12 lo prohíbe expresamente.';
COMMENT ON COLUMN novedades.novedad_ausentismo.dias_totales IS 'DIGITADO por el administrador. Insumo de los días perdidos y del indicador de ausentismo por causa médica del artículo 30 de la Resolución 0312 de 2019.';
COMMENT ON COLUMN novedades.novedad_ausentismo.motivo IS 'Motivo u observaciones (RF-AUS-04).';
COMMENT ON COLUMN novedades.novedad_ausentismo.remunerada IS 'Indicador de novedad remunerada (RF-AUS-03).';
COMMENT ON COLUMN novedades.novedad_ausentismo.codigo_enfermedad IS 'Código de la enfermedad cuando aplica (RF-AUS-03). CIFRADO a nivel de columna por ser dato de salud (criterio C10). De ahí el tipo bytea.';
COMMENT ON COLUMN novedades.novedad_ausentismo.entidad_expedidora IS 'Entidad que expide la incapacidad (RF-AUS-10, CU-044 paso 3).';
COMMENT ON COLUMN novedades.novedad_ausentismo.estado IS 'PENDIENTE al radicarla el empleado; APROBADA cuando el administrador la completa; RECHAZADA con motivo; CANCELADA_POR_RETIRO de forma automática (RN-14).';
COMMENT ON COLUMN novedades.novedad_ausentismo.origen IS 'Si la registró directamente el administrador o provino de una solicitud del empleado (CU-039, CU-040).';
COMMENT ON COLUMN novedades.novedad_ausentismo.motivo_resolucion IS 'Motivo del rechazo, conservado y consultable (CU-041 paso 5).';
COMMENT ON COLUMN novedades.novedad_ausentismo.creada_en IS 'Instante del registro o de la radicación.';
COMMENT ON COLUMN novedades.novedad_ausentismo.periodo IS 'Rango de fechas calculado por la base de datos. Sostiene el índice GiST que resuelve el listado de ausentes del día (CU-048) y la advertencia de traslape (CU-040 FE-03). No es digitable.';

COMMENT ON CONSTRAINT ck_novedad_dias_aprobada ON novedades.novedad_ausentismo IS 'La restricción que caracteriza esta tabla: los días son obligatorios SOLO en estado aprobada (DEC-032). Es la única restricción condicional al estado de todo el modelo, y viene de que solicitud y novedad son una sola entidad.';

CREATE INDEX ix_novedad_periodo_fechas ON novedades.novedad_ausentismo (periodo_laboral_id, fecha_inicio, fecha_fin);
CREATE INDEX ix_novedad_tipo_fecha     ON novedades.novedad_ausentismo (tipo, fecha_inicio);
CREATE INDEX ix_novedad_rango_gist     ON novedades.novedad_ausentismo USING gist (periodo);
COMMENT ON INDEX novedades.ix_novedad_periodo_fechas IS 'Calendario, consolidado y ausentes del día (MER §19).';
COMMENT ON INDEX novedades.ix_novedad_tipo_fecha IS 'Panel de indicadores y reporte de ausentismo, con aislamiento de las causas médicas (CU-117 FA-01).';
COMMENT ON INDEX novedades.ix_novedad_rango_gist IS 'Consulta por solapamiento de rangos, que un B-tree sobre dos fechas no resuelve eficientemente (CU-048, CU-040 FE-03).';

CREATE TABLE novedades.soporte_novedad (
    id                      bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    novedad_ausentismo_id   bigint       NOT NULL REFERENCES novedades.novedad_ausentismo(id) ON DELETE RESTRICT,
    numero                  smallint     NOT NULL,
    archivo_ruta            varchar(512) NOT NULL,
    archivo_nombre_original varchar(255) NOT NULL,
    archivo_formato         varchar(6)   NOT NULL,
    archivo_tamano_bytes    bigint       NOT NULL,
    archivo_hash            char(64)     NOT NULL,
    fecha_carga             timestamptz  NOT NULL DEFAULT now(),
    cargado_por             bigint       REFERENCES seguridad.cuenta_acceso(id) ON DELETE RESTRICT,
    vigente                 boolean      NOT NULL DEFAULT true,
    CONSTRAINT uq_soporte_novedad UNIQUE (novedad_ausentismo_id, numero),
    CONSTRAINT ck_soporte_numero  CHECK (numero >= 1),
    CONSTRAINT ck_soporte_formato CHECK (archivo_formato IN ('PDF','JPG','PNG'))
);
COMMENT ON TABLE  novedades.soporte_novedad IS 'Soporte documental de una novedad (RF-AUS-04, CU-043). Opcional al registrar y adjuntable después. Reemplazarlo conserva el anterior como versión (RN-19).';
COMMENT ON COLUMN novedades.soporte_novedad.id IS 'Clave primaria técnica.';
COMMENT ON COLUMN novedades.soporte_novedad.novedad_ausentismo_id IS 'Novedad a la que respalda.';
COMMENT ON COLUMN novedades.soporte_novedad.numero IS 'Consecutivo de la versión del soporte.';
COMMENT ON COLUMN novedades.soporte_novedad.archivo_ruta IS 'Clave del objeto en el almacenamiento (criterio C9).';
COMMENT ON COLUMN novedades.soporte_novedad.archivo_nombre_original IS 'Nombre original del soporte.';
COMMENT ON COLUMN novedades.soporte_novedad.archivo_formato IS 'PDF, JPG o PNG: la intersección entre «PDF o imagen» de RF-AUS-04 y la lista cerrada del sistema (DEC-035).';
COMMENT ON COLUMN novedades.soporte_novedad.archivo_tamano_bytes IS 'Tamaño en bytes.';
COMMENT ON COLUMN novedades.soporte_novedad.archivo_hash IS 'Huella SHA-256.';
COMMENT ON COLUMN novedades.soporte_novedad.fecha_carga IS 'Instante de la carga.';
COMMENT ON COLUMN novedades.soporte_novedad.cargado_por IS 'Cuenta que cargó el soporte.';
COMMENT ON COLUMN novedades.soporte_novedad.vigente IS 'Marca el soporte actual.';

CREATE UNIQUE INDEX uq_soporte_novedad_vigente ON novedades.soporte_novedad (novedad_ausentismo_id) WHERE vigente;
COMMENT ON INDEX novedades.uq_soporte_novedad_vigente IS 'Un solo soporte vigente por novedad.';

CREATE TABLE novedades.saldo_vacaciones (
    id                 bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    empleado_id        bigint       NOT NULL REFERENCES empleados.empleado(id) ON DELETE RESTRICT,
    periodo_laboral_id bigint       NOT NULL REFERENCES empleados.periodo_laboral(id) ON DELETE RESTRICT,
    dias_disponibles   numeric(6,1) NOT NULL DEFAULT 0,
    observacion        varchar(500),
    actualizado_en     timestamptz  NOT NULL DEFAULT now(),
    CONSTRAINT uq_saldo_periodo UNIQUE (periodo_laboral_id),
    CONSTRAINT ck_saldo_no_negativo CHECK (dias_disponibles >= 0)
);
COMMENT ON TABLE  novedades.saldo_vacaciones IS 'Saldo de días de vacaciones, administrado manualmente en su totalidad (RF-AUS-13, RN-15, DEC-006). Tabla de tres columnas útiles y NINGUNA lógica: el sistema no causa, no prorratea y no descuenta. El historial de ajustes NO está aquí: lo conserva compartido.registro_auditoria con valor anterior y nuevo (CU-045 paso 2), porque duplicarlo crearía dos fuentes de verdad. Pertenece al periodo laboral: el reingreso parte de saldo cero (DEC-035, RN-13).';
COMMENT ON COLUMN novedades.saldo_vacaciones.id IS 'Clave primaria técnica.';
COMMENT ON COLUMN novedades.saldo_vacaciones.empleado_id IS 'Empleado titular del saldo.';
COMMENT ON COLUMN novedades.saldo_vacaciones.periodo_laboral_id IS 'Periodo laboral. Único: un saldo por periodo.';
COMMENT ON COLUMN novedades.saldo_vacaciones.dias_disponibles IS 'Días digitados por el administrador, no negativos (CU-045 FE-01). No debe interpretarse como una liquidación laboral.';
COMMENT ON COLUMN novedades.saldo_vacaciones.observacion IS 'Observación del último ajuste (CU-045 paso 3).';
COMMENT ON COLUMN novedades.saldo_vacaciones.actualizado_en IS 'Instante del último ajuste.';
-- ============================================================================
-- Esquemas asistencia (MER §10), seguridad_social (§11) y notificaciones (§12)
-- ============================================================================

CREATE TABLE asistencia.sincronizacion_hikvision (
    id                   bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    marca_ultima_exitosa timestamptz,
    iniciada_en          timestamptz NOT NULL DEFAULT now(),
    finalizada_en        timestamptz,
    eventos_recibidos    integer     NOT NULL DEFAULT 0,
    incorporados         integer     NOT NULL DEFAULT 0,
    descartados          integer     NOT NULL DEFAULT 0,
    no_resueltos         integer     NOT NULL DEFAULT 0,
    resultado            varchar(10),
    detalle_fallo        varchar(1000),
    disparo_manual       boolean     NOT NULL DEFAULT false,
    CONSTRAINT ck_sincronizacion_resultado CHECK (resultado IS NULL OR resultado IN ('EXITOSA','FALLIDA','PARCIAL')),
    CONSTRAINT ck_sincronizacion_contadores CHECK (eventos_recibidos >= 0 AND incorporados >= 0 AND descartados >= 0 AND no_resueltos >= 0)
);
COMMENT ON TABLE  asistencia.sincronizacion_hikvision IS 'Bitácora de cada ejecución del proceso de sincronización (CU-057 paso 8). Es ESTADO OPERATIVO, no auditoría: la bitácora es de solo inserción y no puede sostener un control de integridad que el proceso lee para operar. Las credenciales de la API NO se almacenan aquí ni en ninguna tabla: se resuelven contra el gestor de secretos (RF-USR-14, Arquitectura.md §6).';
COMMENT ON COLUMN asistencia.sincronizacion_hikvision.id IS 'Clave primaria técnica.';
COMMENT ON COLUMN asistencia.sincronizacion_hikvision.marca_ultima_exitosa IS 'Marca de agua desde la que se solicitaron eventos. NO avanzarla ante un fallo es lo que garantiza que no se pierdan eventos del periodo fallido (CU-057 FE-01).';
COMMENT ON COLUMN asistencia.sincronizacion_hikvision.iniciada_en IS 'Instante de inicio de la ejecución.';
COMMENT ON COLUMN asistencia.sincronizacion_hikvision.finalizada_en IS 'Instante de finalización.';
COMMENT ON COLUMN asistencia.sincronizacion_hikvision.eventos_recibidos IS 'Eventos entregados por la API.';
COMMENT ON COLUMN asistencia.sincronizacion_hikvision.incorporados IS 'Eventos almacenados como marcaciones nuevas.';
COMMENT ON COLUMN asistencia.sincronizacion_hikvision.descartados IS 'Eventos ya incorporados antes. Ejecutar dos veces el proceso no duplica marcaciones (CU-057 criterio 6).';
COMMENT ON COLUMN asistencia.sincronizacion_hikvision.no_resueltos IS 'Eventos sin empleado correspondiente, conservados en lugar de descartarse (CU-057 FA-03).';
COMMENT ON COLUMN asistencia.sincronizacion_hikvision.resultado IS 'Desenlace de la ejecución.';
COMMENT ON COLUMN asistencia.sincronizacion_hikvision.detalle_fallo IS 'Detalle del fallo. Un fallo de autenticación se notifica al administrador porque no se resuelve solo (CU-057 FE-02).';
COMMENT ON COLUMN asistencia.sincronizacion_hikvision.disparo_manual IS 'Verdadero cuando el administrador la disparó sin esperar al intervalo (CU-057 FA-01).';

CREATE TABLE asistencia.mapeo_identidad (
    id                        bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    identificador_dispositivo varchar(120) NOT NULL,
    empleado_id               bigint       NOT NULL REFERENCES empleados.empleado(id) ON DELETE RESTRICT,
    asignado_en               timestamptz  NOT NULL DEFAULT now(),
    estado                    varchar(15)  NOT NULL DEFAULT 'ACTIVO',
    CONSTRAINT ck_mapeo_estado CHECK (estado IN ('ACTIVO','REASIGNADO'))
);
COMMENT ON TABLE  asistencia.mapeo_identidad IS 'Correspondencia entre el identificador del dispositivo Hikvision y el empleado (RF-ASI-03, CU-058). La cédula sigue siendo el identificador del empleado; el del dispositivo es solo una referencia externa que apunta a ella (RN-01).';
COMMENT ON COLUMN asistencia.mapeo_identidad.id IS 'Clave primaria técnica.';
COMMENT ON COLUMN asistencia.mapeo_identidad.identificador_dispositivo IS 'Identificador biométrico o de tarjeta. El índice único es INV-MAP-01: la restricción que impide atribuir a un empleado las marcaciones de otro (CU-058 FE-01).';
COMMENT ON COLUMN asistencia.mapeo_identidad.empleado_id IS 'Empleado al que se atribuyen las marcaciones de ese identificador.';
COMMENT ON COLUMN asistencia.mapeo_identidad.asignado_en IS 'Instante de la asignación.';
COMMENT ON COLUMN asistencia.mapeo_identidad.estado IS 'REASIGNADO cuando el dispositivo reutilizó el identificador para otra persona. Las marcaciones ya incorporadas conservan el empleado que tenían: reasignar hacia atrás falsearía el histórico (CU-058 FA-02).';

CREATE UNIQUE INDEX uq_mapeo_identificador_activo ON asistencia.mapeo_identidad (identificador_dispositivo) WHERE estado = 'ACTIVO';
CREATE INDEX ix_mapeo_empleado ON asistencia.mapeo_identidad (empleado_id);
COMMENT ON INDEX asistencia.uq_mapeo_identificador_activo IS 'INV-MAP-01. Parcial, para permitir la reasignación conservando el histórico.';
COMMENT ON INDEX asistencia.ix_mapeo_empleado IS 'Identificador asignado a un empleado y detección de empleados sin mapeo (CU-058 paso 2).';

CREATE TABLE asistencia.marcacion (
    id                        bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    empleado_id               bigint       NOT NULL REFERENCES empleados.empleado(id) ON DELETE RESTRICT,
    ocurrida_en               timestamptz  NOT NULL,
    fecha_local               date         NOT NULL,
    tipo                      varchar(10)  NOT NULL,
    origen                    varchar(12)  NOT NULL,
    identificador_dispositivo varchar(120),
    id_evento_externo         varchar(160),
    inconsistente             boolean      NOT NULL DEFAULT false,
    registrada_por            bigint       REFERENCES seguridad.cuenta_acceso(id) ON DELETE RESTRICT,
    sincronizacion_id         bigint       REFERENCES asistencia.sincronizacion_hikvision(id) ON DELETE RESTRICT,
    CONSTRAINT ck_marcacion_tipo   CHECK (tipo IN ('ENTRADA','SALIDA')),
    CONSTRAINT ck_marcacion_origen CHECK (origen IN ('DISPOSITIVO','MANUAL')),
    CONSTRAINT ck_marcacion_evento CHECK (origen = 'MANUAL' OR id_evento_externo IS NOT NULL),
    CONSTRAINT ck_marcacion_manual CHECK (origen = 'DISPOSITIVO' OR registrada_por IS NOT NULL)
);
COMMENT ON TABLE  asistencia.marcacion IS 'Evento de entrada o salida. Dato bruto de bitácora: no implica cumplimiento de nada, no se compara contra jornada alguna y no genera alertas ni novedades (RN-17, RN-18). SIN periodo_laboral_id (criterio C7): una marcación es un hecho del dispositivo, no información del vínculo laboral. Las de origen DISPOSITIVO son inmutables (CU-054 FA-01).';
COMMENT ON COLUMN asistencia.marcacion.id IS 'Clave primaria técnica.';
COMMENT ON COLUMN asistencia.marcacion.empleado_id IS 'Empleado al que se atribuye, resuelto por el mapeo de identidad o por la cédula si la API la entrega.';
COMMENT ON COLUMN asistencia.marcacion.ocurrida_en IS 'Instante del evento en zona horaria absoluta.';
COMMENT ON COLUMN asistencia.marcacion.fecha_local IS 'Fecha calendario en la zona de la empresa. Se almacena porque el calendario y el consolidado agrupan por día local, y derivarla en cada consulta impediría usar el índice.';
COMMENT ON COLUMN asistencia.marcacion.tipo IS 'Entrada o salida.';
COMMENT ON COLUMN asistencia.marcacion.origen IS 'DISPOSITIVO o MANUAL. Una marcación biométrica y una digitada tienen distinto valor probatorio; mezclarlas sin distinción haría que el registro perdiera su condición de evidencia externa (INV-MAR-02).';
COMMENT ON COLUMN asistencia.marcacion.identificador_dispositivo IS 'Identificador de origen, conservado para trazabilidad aunque el mapeo cambie.';
COMMENT ON COLUMN asistencia.marcacion.id_evento_externo IS 'Identificador del evento en Hikvision. Es LA CLAVE DE LA IDEMPOTENCIA (INV-MAR-04, CU-057 criterio 6).';
COMMENT ON COLUMN asistencia.marcacion.inconsistente IS 'Marca los eventos con fecha futura o anterior a la vinculación del empleado. Se marcan y se almacenan; nunca se descartan (CU-057 FE-03, DEC-035).';
COMMENT ON COLUMN asistencia.marcacion.registrada_por IS 'Cuenta que registró la marcación manual. Excepción deliberada al criterio C8: distingue el valor probatorio (INV-MAR-02).';
COMMENT ON COLUMN asistencia.marcacion.sincronizacion_id IS 'Ejecución que la incorporó.';

CREATE UNIQUE INDEX uq_marcacion_evento_externo ON asistencia.marcacion (id_evento_externo) WHERE id_evento_externo IS NOT NULL;
CREATE INDEX ix_marcacion_empleado_fecha ON asistencia.marcacion (empleado_id, ocurrida_en);
CREATE INDEX ix_marcacion_empleado_dia   ON asistencia.marcacion (empleado_id, fecha_local);
COMMENT ON INDEX asistencia.uq_marcacion_evento_externo IS 'INV-MAR-04: idempotencia de la sincronización entre ejecuciones sucesivas o solapadas.';
COMMENT ON INDEX asistencia.ix_marcacion_empleado_fecha IS 'Cálculo de horas trabajadas del día (MER §19).';
COMMENT ON INDEX asistencia.ix_marcacion_empleado_dia IS 'Calendario mensual y consolidado general, que agrupan por día local.';

CREATE TABLE asistencia.evento_acceso_no_resuelto (
    id                        bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    identificador_dispositivo varchar(120) NOT NULL,
    ocurrido_en               timestamptz  NOT NULL,
    id_evento_externo         varchar(160) NOT NULL,
    recibido_en               timestamptz  NOT NULL DEFAULT now(),
    carga_original            jsonb,
    estado                    varchar(15)  NOT NULL DEFAULT 'NO_RESUELTO',
    marcacion_id              bigint       REFERENCES asistencia.marcacion(id) ON DELETE RESTRICT,
    CONSTRAINT uq_evento_no_resuelto UNIQUE (id_evento_externo),
    CONSTRAINT ck_evento_estado CHECK (estado IN ('NO_RESUELTO','INCORPORADO')),
    CONSTRAINT ck_evento_incorporado CHECK ((estado = 'INCORPORADO') = (marcacion_id IS NOT NULL))
);
COMMENT ON TABLE  asistencia.evento_acceso_no_resuelto IS 'Eventos cuyo identificador no corresponde a ningún empleado. Se conservan en lugar de descartarse: al completarse el mapeo se incorporan sin haberse perdido (CU-057 FA-03, CU-058 paso 7). TABLA PROPIA y no marcación con empleado nulo: bastaría olvidar el filtro por nulo una vez para que un calendario mostrara marcaciones ajenas.';
COMMENT ON COLUMN asistencia.evento_acceso_no_resuelto.id IS 'Clave primaria técnica.';
COMMENT ON COLUMN asistencia.evento_acceso_no_resuelto.identificador_dispositivo IS 'Identificador reportado, sin correspondencia conocida.';
COMMENT ON COLUMN asistencia.evento_acceso_no_resuelto.ocurrido_en IS 'Instante del evento.';
COMMENT ON COLUMN asistencia.evento_acceso_no_resuelto.id_evento_externo IS 'Identificador en Hikvision, único para no reprocesarlo.';
COMMENT ON COLUMN asistencia.evento_acceso_no_resuelto.recibido_en IS 'Instante de recepción en el sistema.';
COMMENT ON COLUMN asistencia.evento_acceso_no_resuelto.carga_original IS 'Copia íntegra de la respuesta de la API para ese evento, que permite reprocesar sin volver a consultar el sistema externo.';
COMMENT ON COLUMN asistencia.evento_acceso_no_resuelto.estado IS 'NO_RESUELTO o INCORPORADO.';
COMMENT ON COLUMN asistencia.evento_acceso_no_resuelto.marcacion_id IS 'Marcación creada al resolverlo.';

CREATE INDEX ix_evento_no_resuelto ON asistencia.evento_acceso_no_resuelto (identificador_dispositivo) WHERE estado = 'NO_RESUELTO';
COMMENT ON INDEX asistencia.ix_evento_no_resuelto IS 'Listado de identificadores con eventos pendientes (CU-058 paso 3) y reproceso al establecer la correspondencia.';

-- ---------------------------------------------------------------------------
CREATE TABLE seguridad_social.planilla_pila (
    id                      bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    periodo_pago_anio       smallint      NOT NULL,
    periodo_pago_mes        smallint      NOT NULL,
    identificador_planilla  varchar(60)   NOT NULL,
    valor                   numeric(16,2) NOT NULL,
    archivo_ruta            varchar(512)  NOT NULL,
    archivo_nombre_original varchar(255)  NOT NULL,
    archivo_formato         varchar(6)    NOT NULL,
    archivo_tamano_bytes    bigint        NOT NULL,
    archivo_hash            char(64)      NOT NULL,
    estado                  varchar(20)   NOT NULL DEFAULT 'ACTIVA',
    motivo_retiro           varchar(500),
    cargada_en              timestamptz   NOT NULL DEFAULT now(),
    cargada_por             bigint        REFERENCES seguridad.cuenta_acceso(id) ON DELETE RESTRICT,
    CONSTRAINT ck_planilla_estado  CHECK (estado IN ('ACTIVA','RETIRADA_DE_VISTA')),
    CONSTRAINT ck_planilla_retiro  CHECK (estado <> 'RETIRADA_DE_VISTA' OR motivo_retiro IS NOT NULL),
    CONSTRAINT ck_planilla_valor   CHECK (valor >= 0),
    CONSTRAINT ck_planilla_mes     CHECK (periodo_pago_mes BETWEEN 1 AND 12),
    CONSTRAINT ck_planilla_anio    CHECK (periodo_pago_anio BETWEEN 2000 AND 2200),
    CONSTRAINT ck_planilla_formato CHECK (archivo_formato IN ('PDF','JPG','PNG','XLSX')),
    CONSTRAINT ck_planilla_no_futuro CHECK (make_date(periodo_pago_anio, periodo_pago_mes, 1) <= CURRENT_DATE)
);
COMMENT ON TABLE  seguridad_social.planilla_pila IS 'Soporte de pago de seguridad social (RF-SS-01). El módulo NO liquida, no calcula montos ni valida que lo pagado corresponda a lo debido: la liquidación está fuera del alcance (§4.4). SIN restricción de unicidad sobre periodo e identificador: una planilla nueva del mismo periodo NO sustituye a la anterior, porque correcciones y ajustes posteriores son casos reales (INV-PIL-01, CU-066 FA-02).';
COMMENT ON COLUMN seguridad_social.planilla_pila.id IS 'Clave primaria técnica.';
COMMENT ON COLUMN seguridad_social.planilla_pila.periodo_pago_anio IS 'Año del periodo de pago. Junto con el mes forma el periodo, descompuesto en dos columnas como en el MER §11.1.';
COMMENT ON COLUMN seguridad_social.planilla_pila.periodo_pago_mes IS 'Mes del periodo de pago, de 1 a 12.';
COMMENT ON COLUMN seguridad_social.planilla_pila.identificador_planilla IS 'Número asignado por el operador de PILA.';
COMMENT ON COLUMN seguridad_social.planilla_pila.valor IS 'Valor reportado, no negativo (CU-066 FE-02). Alimenta el total reportado del listado (RF-SS-02).';
COMMENT ON COLUMN seguridad_social.planilla_pila.archivo_ruta IS 'Clave del objeto de soporte en el almacenamiento (criterio C9).';
COMMENT ON COLUMN seguridad_social.planilla_pila.archivo_nombre_original IS 'Nombre original del soporte.';
COMMENT ON COLUMN seguridad_social.planilla_pila.archivo_formato IS 'Formato del soporte de pago.';
COMMENT ON COLUMN seguridad_social.planilla_pila.archivo_tamano_bytes IS 'Tamaño en bytes.';
COMMENT ON COLUMN seguridad_social.planilla_pila.archivo_hash IS 'Huella SHA-256.';
COMMENT ON COLUMN seguridad_social.planilla_pila.estado IS 'ACTIVA o RETIRADA_DE_VISTA. Retirar recalcula el total reportado (CU-069 paso 6).';
COMMENT ON COLUMN seguridad_social.planilla_pila.motivo_retiro IS 'Obligatorio al retirar: que una planilla desaparezca sin constancia dejaría un vacío imposible de explicar ante una inspección (CU-069).';
COMMENT ON COLUMN seguridad_social.planilla_pila.cargada_en IS 'Instante de la carga. Excepción deliberada al criterio C8: RF-SS-05 lo exige como funcionalidad, no como traza.';
COMMENT ON COLUMN seguridad_social.planilla_pila.cargada_por IS 'Cuenta administradora que cargó la planilla (RF-SS-05). Misma excepción a C8.';

CREATE INDEX ix_planilla_periodo ON seguridad_social.planilla_pila (periodo_pago_anio DESC, periodo_pago_mes DESC);
CREATE INDEX ix_planilla_identificador ON seguridad_social.planilla_pila (identificador_planilla);
COMMENT ON INDEX seguridad_social.ix_planilla_periodo IS 'Filtro por rango de fechas y orden por defecto del listado (RF-SS-02).';
COMMENT ON INDEX seguridad_social.ix_planilla_identificador IS 'Filtro por número de planilla (RF-SS-02).';

CREATE TABLE seguridad_social.cobertura_planilla (
    id                    bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    planilla_pila_id      bigint NOT NULL REFERENCES seguridad_social.planilla_pila(id) ON DELETE RESTRICT,
    empleado_id           bigint NOT NULL REFERENCES empleados.empleado(id) ON DELETE RESTRICT,
    periodo_laboral_id    bigint REFERENCES empleados.periodo_laboral(id) ON DELETE RESTRICT,
    fecha_retiro_empleado date,
    CONSTRAINT uq_cobertura UNIQUE (planilla_pila_id, empleado_id)
);
COMMENT ON TABLE  seguridad_social.cobertura_planilla IS 'Asociación con atributos propios: empleados cubiertos por una planilla. Los SELECCIONA EL ADMINISTRADOR al cargar (DEC-034); leerlos del archivo exigiría interpretar un formato externo que ningún requisito especifica y que cambia con cada operador. Es el único contexto donde los empleados retirados aparecen de forma habitual en las vistas activas, por exigencia de RF-SS-03.';
COMMENT ON COLUMN seguridad_social.cobertura_planilla.id IS 'Clave primaria técnica; la asociación la lleva por tener atributos propios (criterio C3).';
COMMENT ON COLUMN seguridad_social.cobertura_planilla.planilla_pila_id IS 'Planilla que cubre al empleado.';
COMMENT ON COLUMN seguridad_social.cobertura_planilla.empleado_id IS 'Empleado cubierto.';
COMMENT ON COLUMN seguridad_social.cobertura_planilla.periodo_laboral_id IS 'Periodo laboral vigente en la fecha de pago. Nulo cuando la planilla es anterior a la migración y no puede atribuirse a un periodo.';
COMMENT ON COLUMN seguridad_social.cobertura_planilla.fecha_retiro_empleado IS 'Fecha de retiro que la planilla reporta (RF-SS-04). Es un dato de la planilla, no del sistema: puede diferir de la registrada en el periodo laboral, y esa diferencia es en sí misma información útil.';

CREATE INDEX ix_cobertura_empleado ON seguridad_social.cobertura_planilla (empleado_id);
COMMENT ON INDEX seguridad_social.ix_cobertura_empleado IS 'Planillas que cubren a un empleado, desde su ficha (CU-067 FA-01, MER §19).';

-- ---------------------------------------------------------------------------
CREATE TABLE notificaciones.notificacion (
    id                    bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    destinatario_cuenta_id bigint       NOT NULL REFERENCES seguridad.cuenta_acceso(id) ON DELETE RESTRICT,
    tipo                  varchar(40)   NOT NULL,
    titulo                varchar(200)  NOT NULL,
    descripcion           varchar(1000),
    origen_entidad_tipo   varchar(60),
    origen_entidad_id     bigint,
    estado                varchar(10)   NOT NULL DEFAULT 'NO_LEIDA',
    canal                 varchar(20)   NOT NULL DEFAULT 'INTERNO',
    emitida_en            timestamptz   NOT NULL DEFAULT now(),
    leida_en              timestamptz,
    CONSTRAINT ck_notificacion_estado CHECK (estado IN ('NO_LEIDA','LEIDA')),
    CONSTRAINT ck_notificacion_canal  CHECK (canal IN ('INTERNO','INTERNO_Y_CORREO')),
    CONSTRAINT ck_notificacion_lectura CHECK ((estado = 'LEIDA') = (leida_en IS NOT NULL)),
    CONSTRAINT ck_notificacion_tipo CHECK (tipo IN (
        'CONTRATO_PROXIMO_A_VENCER','DOCUMENTO_PROXIMO_A_VENCER','SOLICITUD_AUSENTISMO_PENDIENTE',
        'SOLICITUD_AUSENTISMO_RESUELTA','EXAMEN_MEDICO_PROXIMO','ACTIVIDAD_PROGRAMADA',
        'SOLICITUD_HABILITACION','SEGURIDAD_DE_CUENTA','FIRMA_PENDIENTE','RETIRO_PROCESADO'))
);
COMMENT ON TABLE  notificaciones.notificacion IS 'Bandeja interna del destinatario (RF-NOT-06, CU-120). Cada usuario ve exclusivamente las suyas, verificado en el servidor (RN-09). NINGÚN tipo proviene del contexto de asistencia: los registros de Hikvision no generan notificaciones (RN-18). Ninguna notificación se elimina (RN-19).';
COMMENT ON COLUMN notificaciones.notificacion.id IS 'Clave primaria técnica.';
COMMENT ON COLUMN notificaciones.notificacion.destinatario_cuenta_id IS 'Cuenta destinataria. Un evento con varios destinatarios genera una fila por cada uno, para que cada quien conserve su propio estado de lectura (CU-119 FA-02).';
COMMENT ON COLUMN notificaciones.notificacion.tipo IS 'Tipo de evento notificable de la tabla de CU-119.';
COMMENT ON COLUMN notificaciones.notificacion.titulo IS 'Título de la notificación.';
COMMENT ON COLUMN notificaciones.notificacion.descripcion IS 'Descripción. Su contenido no puede exponer información a la que el destinatario no tenga acceso por su rol.';
COMMENT ON COLUMN notificaciones.notificacion.origen_entidad_tipo IS 'Tipo de la entidad de origen. Referencia polimórfica sin FK: la bandeja apunta a entidades de todos los contextos.';
COMMENT ON COLUMN notificaciones.notificacion.origen_entidad_id IS 'Identificador de la entidad de origen. Si ya no está en la vista activa se muestra su estado actual, no un enlace roto (CU-120 FE-02).';
COMMENT ON COLUMN notificaciones.notificacion.estado IS 'NO_LEIDA o LEIDA.';
COMMENT ON COLUMN notificaciones.notificacion.canal IS 'INTERNO_Y_CORREO solo en las notificaciones de seguridad al administrador: es la única excepción al canal de RF-NOT-06, y existe porque un administrador bloqueado no puede leer su bandeja (RF-USR-15).';
COMMENT ON COLUMN notificaciones.notificacion.emitida_en IS 'Instante de emisión.';
COMMENT ON COLUMN notificaciones.notificacion.leida_en IS 'Instante de lectura, ligado al estado por CHECK.';

CREATE INDEX ix_notificacion_bandeja ON notificaciones.notificacion (destinatario_cuenta_id, estado, emitida_en DESC);
COMMENT ON INDEX notificaciones.ix_notificacion_bandeja IS 'Bandeja ordenada con las no leídas destacadas y contador de pendientes (CU-120 FA-03, MER §19).';

CREATE TABLE notificaciones.configuracion_anticipacion (
    id smallint PRIMARY KEY DEFAULT 1,
    actualizada_en timestamptz NOT NULL DEFAULT now(),
    CONSTRAINT ck_configuracion_singleton CHECK (id = 1)
);
COMMENT ON TABLE  notificaciones.configuracion_anticipacion IS 'Singleton: una sola fila, garantizada por CHECK (id = 1). La anticipación es UN ÚNICO parámetro para todo el sistema y aplica por igual a documentos, contratos, exámenes médicos y capacitaciones; no se configura por tipo de objeto (RF-NOT-07).';
COMMENT ON COLUMN notificaciones.configuracion_anticipacion.id IS 'Clave primaria fijada a 1 por restricción CHECK, que es lo que limita la tabla a una fila.';
COMMENT ON COLUMN notificaciones.configuracion_anticipacion.actualizada_en IS 'Instante del último cambio. El cambio aplica hacia adelante: un hito que quedó atrás no se emite retroactivamente (CU-121).';

CREATE TABLE notificaciones.hito_anticipacion (
    id              bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    configuracion_id smallint    NOT NULL DEFAULT 1 REFERENCES notificaciones.configuracion_anticipacion(id) ON DELETE RESTRICT,
    cantidad        smallint    NOT NULL,
    unidad          varchar(20) NOT NULL,
    CONSTRAINT uq_hito UNIQUE (cantidad, unidad),
    CONSTRAINT ck_hito_cantidad CHECK (cantidad > 0),
    CONSTRAINT ck_hito_unidad   CHECK (unidad IN ('DIAS_CALENDARIO','MESES'))
);
COMMENT ON TABLE  notificaciones.hito_anticipacion IS 'Hitos de anticipación de las alertas (RF-NOT-07, CU-121). Es una TABLA y no una enumeración porque CU-121 permite al administrador agregar y eliminar hitos (corrección registrada en DEC-035). La invariante «al menos un hito» (INV-CFG-01) no es expresable como restricción de tabla y se custodia en el dominio: dejar la configuración vacía desactivaría en silencio todas las alertas de vencimiento.';
COMMENT ON COLUMN notificaciones.hito_anticipacion.id IS 'Clave primaria técnica.';
COMMENT ON COLUMN notificaciones.hito_anticipacion.configuracion_id IS 'Configuración a la que pertenece; siempre 1 por ser singleton.';
COMMENT ON COLUMN notificaciones.hito_anticipacion.cantidad IS 'Cantidad de la anticipación, positiva (INV-CFG-02).';
COMMENT ON COLUMN notificaciones.hito_anticipacion.unidad IS 'La unidad es necesaria porque el aviso de un mes se calcula sobre el mismo día del mes anterior y los demás en días calendario: sin distinguirlas, «un mes» y «30 días» producirían fechas distintas (RF-NOT-07, DEC-035).';

CREATE TABLE notificaciones.ejecucion_vencimientos (
    id                  bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    entidad_tipo        varchar(25) NOT NULL,
    iniciada_en         timestamptz NOT NULL DEFAULT now(),
    finalizada_en       timestamptz,
    elementos_revisados integer     NOT NULL DEFAULT 0,
    avisos_emitidos     integer     NOT NULL DEFAULT 0,
    resultado           varchar(10),
    detalle_fallo       varchar(1000),
    ultimo_id_procesado bigint,
    CONSTRAINT ck_ejecucion_entidad   CHECK (entidad_tipo IN ('DOCUMENTO','CONTRATO','EVALUACION_MEDICA','ACTIVIDAD')),
    CONSTRAINT ck_ejecucion_resultado CHECK (resultado IS NULL OR resultado IN ('EXITOSA','FALLIDA','PARCIAL')),
    CONSTRAINT ck_ejecucion_contadores CHECK (elementos_revisados >= 0 AND avisos_emitidos >= 0)
);
COMMENT ON TABLE  notificaciones.ejecucion_vencimientos IS 'Bitácora del proceso programado de detección de vencimientos. AÑADIDA respecto del MER v1.0 por exigencia de CU-030 FE-02 y CU-037 FE-02, que obligan a «conservar el punto alcanzado para no duplicar ni omitir notificaciones al reintentar». Es el equivalente de asistencia.sincronizacion_hikvision y responde al mismo criterio: es estado operativo que el proceso lee para operar, y la bitácora de auditoría es de solo inserción y no puede sostenerlo.';
COMMENT ON COLUMN notificaciones.ejecucion_vencimientos.id IS 'Clave primaria técnica.';
COMMENT ON COLUMN notificaciones.ejecucion_vencimientos.entidad_tipo IS 'Tipo de objeto recorrido en esta ejecución del motor único de vencimientos (DEC-028).';
COMMENT ON COLUMN notificaciones.ejecucion_vencimientos.iniciada_en IS 'Instante de inicio.';
COMMENT ON COLUMN notificaciones.ejecucion_vencimientos.finalizada_en IS 'Instante de finalización.';
COMMENT ON COLUMN notificaciones.ejecucion_vencimientos.elementos_revisados IS 'Elementos recorridos en la ejecución.';
COMMENT ON COLUMN notificaciones.ejecucion_vencimientos.avisos_emitidos IS 'Avisos generados en la ejecución.';
COMMENT ON COLUMN notificaciones.ejecucion_vencimientos.resultado IS 'Desenlace de la ejecución.';
COMMENT ON COLUMN notificaciones.ejecucion_vencimientos.detalle_fallo IS 'Detalle del fallo, cuando lo hubo.';
COMMENT ON COLUMN notificaciones.ejecucion_vencimientos.ultimo_id_procesado IS 'Último identificador procesado, para reanudar sin duplicar ni omitir (CU-030 FE-02).';
-- ============================================================================
-- Esquemas biblioteca (MER §14), matrices (§15) y firma (§16)
-- ============================================================================

CREATE TABLE biblioteca.biblioteca_documental (
    id           bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    nombre       citext       NOT NULL,
    descripcion  varchar(500),
    proceso_sst  varchar(40),
    estado       varchar(15)  NOT NULL DEFAULT 'ACTIVO',
    carpeta_raiz_id bigint,
    CONSTRAINT uq_biblioteca_nombre UNIQUE (nombre),
    CONSTRAINT uq_biblioteca_proceso UNIQUE (proceso_sst),
    CONSTRAINT ck_biblioteca_estado  CHECK (estado IN ('ACTIVO','DESACTIVADO')),
    CONSTRAINT ck_biblioteca_proceso CHECK (proceso_sst IS NULL OR proceso_sst IN (
        'PLAN_DE_EMERGENCIAS','PLAN_DE_SANEAMIENTO_HOTEL','PLAN_DE_SANEAMIENTO_RESTAURANTE',
        'PHVA_PLANEAR','PHVA_HACER','PHVA_VERIFICAR','PHVA_ACTUAR'))
);
COMMENT ON TABLE  biblioteca.biblioteca_documental IS 'Espacio documental genérico de solo almacenamiento (RF-BIB-01, CU-107). Principal mecanismo de escalabilidad: sin él, cada proceso documental nuevo exigiría desarrollo. ACCESO EXCLUSIVO DEL ADMINISTRADOR (DEC-039): no existe tabla de permisos ni columna de visibilidad para empleados, porque el contenido es documentación del SG-SST y no información del empleado.';
COMMENT ON COLUMN biblioteca.biblioteca_documental.id IS 'Clave primaria técnica.';
COMMENT ON COLUMN biblioteca.biblioteca_documental.nombre IS 'Nombre único e insensible a mayúsculas (CU-107 FE-01).';
COMMENT ON COLUMN biblioteca.biblioteca_documental.descripcion IS 'Propósito de la biblioteca.';
COMMENT ON COLUMN biblioteca.biblioteca_documental.proceso_sst IS 'Proceso de SST que esta biblioteca instancia, cuando corresponde (RF-SST-03, RF-SST-10, RF-SST-15). Único. Es una columna y no una tabla de correspondencia: resuelve en un solo campo qué biblioteca abre CU-088, CU-089 y CU-095, sin depender del nombre, que es editable. Nulo en las bibliotecas que el administrador crea libremente.';
COMMENT ON COLUMN biblioteca.biblioteca_documental.estado IS 'Desactivar la retira del menú pero conserva su contenido (CU-107 FA-02, RN-19).';
COMMENT ON COLUMN biblioteca.biblioteca_documental.carpeta_raiz_id IS 'Carpeta raíz de la biblioteca, creada junto con ella.';

CREATE TABLE biblioteca.carpeta_biblioteca (
    id                       bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    biblioteca_documental_id bigint       NOT NULL REFERENCES biblioteca.biblioteca_documental(id) ON DELETE RESTRICT,
    carpeta_padre_id         bigint       REFERENCES biblioteca.carpeta_biblioteca(id) ON DELETE RESTRICT,
    nombre                   citext       NOT NULL,
    ruta                     varchar(1000) NOT NULL,
    estado                   varchar(20)  NOT NULL DEFAULT 'VISIBLE',
    CONSTRAINT ck_carpeta_estado  CHECK (estado IN ('VISIBLE','RETIRADO_DE_VISTA')),
    CONSTRAINT ck_carpeta_autoref CHECK (carpeta_padre_id IS NULL OR carpeta_padre_id <> id),
    CONSTRAINT ck_carpeta_ruta    CHECK (ruta LIKE '/%')
);
COMMENT ON TABLE  biblioteca.carpeta_biblioteca IS 'Estructura jerárquica de carpetas (RF-BIB-02, CU-108). La AUSENCIA DE CICLOS (INV-CAR-B-02) no es expresable como restricción de tabla: se verifica en el servicio de aplicación recorriendo la cadena de ancestros antes de mover, apoyándose en la ruta materializada.';
COMMENT ON COLUMN biblioteca.carpeta_biblioteca.id IS 'Clave primaria técnica.';
COMMENT ON COLUMN biblioteca.carpeta_biblioteca.biblioteca_documental_id IS 'Biblioteca a la que pertenece.';
COMMENT ON COLUMN biblioteca.carpeta_biblioteca.carpeta_padre_id IS 'Carpeta contenedora. Nulo en la raíz.';
COMMENT ON COLUMN biblioteca.carpeta_biblioteca.nombre IS 'Nombre único DENTRO de su contenedora, no en toda la biblioteca (INV-CAR-B-01).';
COMMENT ON COLUMN biblioteca.carpeta_biblioteca.ruta IS 'Ruta materializada de identificadores desde la raíz, con el formato /1/5/9/. Dato derivado que la aplicación mantiene al mover; existe por rendimiento del listado de subárboles y para detectar ciclos sin recursión.';
COMMENT ON COLUMN biblioteca.carpeta_biblioteca.estado IS 'Retirar de la vista conserva la carpeta y su contenido (CU-108 FA-02, RN-19).';

CREATE UNIQUE INDEX uq_carpeta_nombre_en_padre ON biblioteca.carpeta_biblioteca (COALESCE(carpeta_padre_id, 0), nombre) WHERE estado = 'VISIBLE';
CREATE INDEX ix_carpeta_ruta ON biblioteca.carpeta_biblioteca (biblioteca_documental_id, ruta varchar_pattern_ops);
COMMENT ON INDEX biblioteca.uq_carpeta_nombre_en_padre IS 'INV-CAR-B-01. Se usa COALESCE porque en SQL dos NULL no colisionan, y sin él dos carpetas raíz podrían llamarse igual.';
COMMENT ON INDEX biblioteca.ix_carpeta_ruta IS 'Listado de un subárbol completo por prefijo de ruta, sin consulta recursiva.';

ALTER TABLE biblioteca.biblioteca_documental
    ADD CONSTRAINT fk_biblioteca_raiz FOREIGN KEY (carpeta_raiz_id) REFERENCES biblioteca.carpeta_biblioteca(id) ON DELETE RESTRICT;

CREATE TABLE biblioteca.archivo_biblioteca (
    id                     bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    carpeta_biblioteca_id  bigint      NOT NULL REFERENCES biblioteca.carpeta_biblioteca(id) ON DELETE RESTRICT,
    nombre                 citext      NOT NULL,
    estado                 varchar(20) NOT NULL DEFAULT 'VISIBLE',
    CONSTRAINT ck_archivo_biblioteca_estado CHECK (estado IN ('VISIBLE','RETIRADO_DE_VISTA'))
);
COMMENT ON TABLE  biblioteca.archivo_biblioteca IS 'Archivo lógico dentro de una carpeta. Es el contenedor de versiones: subir un archivo con nombre existente crea una versión nueva, nunca sobrescribe (RF-BIB-03, CU-109 FA-01).';
COMMENT ON COLUMN biblioteca.archivo_biblioteca.id IS 'Clave primaria técnica.';
COMMENT ON COLUMN biblioteca.archivo_biblioteca.carpeta_biblioteca_id IS 'Carpeta que lo contiene.';
COMMENT ON COLUMN biblioteca.archivo_biblioteca.nombre IS 'Nombre único dentro de su carpeta: es lo que hace que una carga con nombre repetido se interprete como versión y no como archivo nuevo.';
COMMENT ON COLUMN biblioteca.archivo_biblioteca.estado IS 'Retirar de la vista conserva el archivo y sus versiones (CU-110 FA-01).';

CREATE UNIQUE INDEX uq_archivo_biblioteca_nombre ON biblioteca.archivo_biblioteca (carpeta_biblioteca_id, nombre) WHERE estado = 'VISIBLE';
COMMENT ON INDEX biblioteca.uq_archivo_biblioteca_nombre IS 'Unicidad del nombre dentro de la carpeta.';

CREATE TABLE biblioteca.version_archivo (
    id                      bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    archivo_biblioteca_id   bigint       NOT NULL REFERENCES biblioteca.archivo_biblioteca(id) ON DELETE RESTRICT,
    numero                  smallint     NOT NULL,
    archivo_ruta            varchar(512) NOT NULL,
    archivo_nombre_original varchar(255) NOT NULL,
    archivo_formato         varchar(6)   NOT NULL,
    archivo_tamano_bytes    bigint       NOT NULL,
    archivo_hash            char(64)     NOT NULL,
    fecha_carga             timestamptz  NOT NULL DEFAULT now(),
    cargado_por             bigint       REFERENCES seguridad.cuenta_acceso(id) ON DELETE RESTRICT,
    vigente                 boolean      NOT NULL DEFAULT true,
    CONSTRAINT uq_version_archivo UNIQUE (archivo_biblioteca_id, numero),
    CONSTRAINT ck_version_archivo_numero  CHECK (numero >= 1),
    CONSTRAINT ck_version_archivo_formato CHECK (archivo_formato IN ('PDF','JPG','PNG','DOCX','XLSX')),
    CONSTRAINT ck_version_archivo_tamano  CHECK (archivo_tamano_bytes > 0)
);
COMMENT ON TABLE  biblioteca.version_archivo IS 'Versiones de un archivo de biblioteca (RF-BIB-03, CU-110). RESTAURAR una versión antigua INSERTA UNA FILA NUEVA, no reactiva la anterior (INV-VAR-02): la secuencia de número queda completa y sin saltos, y el historial refleja que hubo una restauración.';
COMMENT ON COLUMN biblioteca.version_archivo.id IS 'Clave primaria técnica.';
COMMENT ON COLUMN biblioteca.version_archivo.archivo_biblioteca_id IS 'Archivo lógico al que pertenece.';
COMMENT ON COLUMN biblioteca.version_archivo.numero IS 'Consecutivo de la versión, desde 1.';
COMMENT ON COLUMN biblioteca.version_archivo.archivo_ruta IS 'Clave del objeto en el almacenamiento (criterio C9).';
COMMENT ON COLUMN biblioteca.version_archivo.archivo_nombre_original IS 'Nombre original del archivo.';
COMMENT ON COLUMN biblioteca.version_archivo.archivo_formato IS 'Formato de la lista cerrada del sistema (DEC-030).';
COMMENT ON COLUMN biblioteca.version_archivo.archivo_tamano_bytes IS 'Tamaño en bytes. El límite máximo depende del hosting (DEC-038) y se aplica en la aplicación.';
COMMENT ON COLUMN biblioteca.version_archivo.archivo_hash IS 'Huella SHA-256.';
COMMENT ON COLUMN biblioteca.version_archivo.fecha_carga IS 'Instante de la carga. Excepción deliberada al criterio C8: CU-110 lo muestra al consultar versiones.';
COMMENT ON COLUMN biblioteca.version_archivo.cargado_por IS 'Cuenta que efectuó la carga. Misma excepción a C8.';
COMMENT ON COLUMN biblioteca.version_archivo.vigente IS 'Marca la versión actual.';

CREATE UNIQUE INDEX uq_version_archivo_vigente ON biblioteca.version_archivo (archivo_biblioteca_id) WHERE vigente;
COMMENT ON INDEX biblioteca.uq_version_archivo_vigente IS 'Una sola versión vigente por archivo.';

-- ---------------------------------------------------------------------------
-- Esquema matrices — cierre de ABIERTO-29
-- ---------------------------------------------------------------------------
CREATE TABLE matrices.definicion_matriz (
    id           bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    codigo       varchar(60)  NOT NULL,
    nombre       varchar(160) NOT NULL,
    modulo_dueno varchar(30)  NOT NULL,
    estado       varchar(15)  NOT NULL DEFAULT 'ACTIVO',
    CONSTRAINT uq_definicion_matriz UNIQUE (codigo),
    CONSTRAINT ck_definicion_matriz_estado CHECK (estado IN ('ACTIVO','DESACTIVADO'))
);
COMMENT ON TABLE  matrices.definicion_matriz IS 'Definición de cada matriz estructurada (§6.15, DEC-036). ALMACENAMIENTO GENÉRICO en el contexto de matrices, con el significado definido por el módulo dueño: la nota de arquitectura de M12 confundía dónde vive el dato con quién define su significado, y DEC-036 las separó. Con almacenamiento propio por módulo, crear una matriz nueva exigiría desarrollo y la promesa de DEC-020 sería falsa.';
COMMENT ON COLUMN matrices.definicion_matriz.id IS 'Clave primaria técnica.';
COMMENT ON COLUMN matrices.definicion_matriz.codigo IS 'Código estable e inmutable de la matriz.';
COMMENT ON COLUMN matrices.definicion_matriz.nombre IS 'Nombre legible.';
COMMENT ON COLUMN matrices.definicion_matriz.modulo_dueno IS 'Contexto que define el significado de la matriz y sus reglas de negocio: M10 la de riesgos, M08 las planillas PILA, M09 los cronogramas.';
COMMENT ON COLUMN matrices.definicion_matriz.estado IS 'Permite retirar una matriz del menú sin borrar sus datos.';

CREATE TABLE matrices.columna_matriz (
    id                      bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    definicion_matriz_id    bigint       NOT NULL REFERENCES matrices.definicion_matriz(id) ON DELETE RESTRICT,
    nombre                  varchar(160) NOT NULL,
    tipo_dato               varchar(25)  NOT NULL,
    obligatoria             boolean      NOT NULL DEFAULT false,
    catalogo_parametrico_id bigint       REFERENCES empleados.catalogo_parametrico(id) ON DELETE RESTRICT,
    orden                   smallint     NOT NULL DEFAULT 0,
    estado                  varchar(15)  NOT NULL DEFAULT 'ACTIVO',
    CONSTRAINT uq_columna_matriz UNIQUE (definicion_matriz_id, nombre),
    CONSTRAINT uq_columna_orden  UNIQUE (definicion_matriz_id, orden),
    CONSTRAINT ck_columna_estado CHECK (estado IN ('ACTIVO','DESACTIVADO')),
    CONSTRAINT ck_columna_tipo   CHECK (tipo_dato IN ('TEXTO','ENTERO','DECIMAL','FECHA','BOOLEANO','SELECCION_DE_CATALOGO','SELECCION_DE_CARGO','ARCHIVO')),
    CONSTRAINT ck_columna_catalogo CHECK (tipo_dato <> 'SELECCION_DE_CATALOGO' OR catalogo_parametrico_id IS NOT NULL)
);
COMMENT ON TABLE  matrices.columna_matriz IS 'Columnas de cada matriz, en metadatos (DEC-020). Una columna SE DESACTIVA, NUNCA SE ELIMINA, Y SU TIPO NO CAMBIA (INV-DMA-03): es lo que elimina el problema de migración de datos que hacía costoso el mecanismo.';
COMMENT ON COLUMN matrices.columna_matriz.id IS 'Clave primaria técnica.';
COMMENT ON COLUMN matrices.columna_matriz.definicion_matriz_id IS 'Matriz a la que pertenece.';
COMMENT ON COLUMN matrices.columna_matriz.nombre IS 'Encabezado mostrado en la grilla y en el archivo exportado; único dentro de la matriz. Es lo que empareja la plantilla de importación con la matriz destino (CU-113).';
COMMENT ON COLUMN matrices.columna_matriz.tipo_dato IS 'Base de la validación celda a celda (CU-111 paso 4). DEC-038 cerró la lista en seis tipos y previó revisarla al modelar M10; se amplía aquí a ocho con SELECCION_DE_CARGO, que la matriz de riesgos y el listado maestro necesitan (RF-SST-01, RF-SST-16), y ARCHIVO, que exige la evidencia fotográfica de RF-SST-16.';
COMMENT ON COLUMN matrices.columna_matriz.obligatoria IS 'Si la celda debe estar diligenciada para guardar la fila (CU-111 FE-02).';
COMMENT ON COLUMN matrices.columna_matriz.catalogo_parametrico_id IS 'Catálogo del que toma valores, cuando el tipo es SELECCION_DE_CATALOGO.';
COMMENT ON COLUMN matrices.columna_matriz.orden IS 'Posición de la columna en la grilla.';
COMMENT ON COLUMN matrices.columna_matriz.estado IS 'Desactivar retira la columna de la grilla sin borrar los valores registrados.';

CREATE TABLE matrices.fila_matriz (
    id                   bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    definicion_matriz_id bigint      NOT NULL REFERENCES matrices.definicion_matriz(id) ON DELETE RESTRICT,
    estado               varchar(20) NOT NULL DEFAULT 'VISIBLE',
    motivo_retiro        varchar(500),
    CONSTRAINT ck_fila_estado CHECK (estado IN ('VISIBLE','RETIRADO_DE_VISTA')),
    CONSTRAINT ck_fila_retiro CHECK (estado <> 'RETIRADO_DE_VISTA' OR motivo_retiro IS NOT NULL)
);
COMMENT ON TABLE  matrices.fila_matriz IS 'Fila de una matriz. Se retira de la vista, nunca se elimina, y conserva su historial de cambios en la auditoría (CU-111 FA-03, RN-19).';
COMMENT ON COLUMN matrices.fila_matriz.id IS 'Clave primaria técnica.';
COMMENT ON COLUMN matrices.fila_matriz.definicion_matriz_id IS 'Matriz a la que pertenece la fila.';
COMMENT ON COLUMN matrices.fila_matriz.estado IS 'VISIBLE o RETIRADO_DE_VISTA.';
COMMENT ON COLUMN matrices.fila_matriz.motivo_retiro IS 'Obligatorio al retirar de la vista, conforme al criterio C6.';

CREATE INDEX ix_fila_matriz ON matrices.fila_matriz (definicion_matriz_id) WHERE estado = 'VISIBLE';
COMMENT ON INDEX matrices.ix_fila_matriz IS 'Carga de la grilla activa de una matriz (CU-111).';

CREATE TABLE matrices.valor_celda (
    fila_matriz_id       bigint NOT NULL REFERENCES matrices.fila_matriz(id) ON DELETE RESTRICT,
    columna_matriz_id    bigint NOT NULL REFERENCES matrices.columna_matriz(id) ON DELETE RESTRICT,
    valor_texto          text,
    valor_numero         numeric(18,4),
    valor_fecha          date,
    valor_booleano       boolean,
    elemento_catalogo_id bigint REFERENCES empleados.elemento_catalogo(id) ON DELETE RESTRICT,
    cargo_id             bigint REFERENCES empleados.cargo(id) ON DELETE RESTRICT,
    archivo_ruta         varchar(512),
    archivo_nombre_original varchar(255),
    archivo_hash         char(64),
    PRIMARY KEY (fila_matriz_id, columna_matriz_id),
    CONSTRAINT ck_celda_un_solo_valor CHECK (
        (CASE WHEN valor_texto          IS NOT NULL THEN 1 ELSE 0 END
       + CASE WHEN valor_numero         IS NOT NULL THEN 1 ELSE 0 END
       + CASE WHEN valor_fecha          IS NOT NULL THEN 1 ELSE 0 END
       + CASE WHEN valor_booleano       IS NOT NULL THEN 1 ELSE 0 END
       + CASE WHEN elemento_catalogo_id IS NOT NULL THEN 1 ELSE 0 END
       + CASE WHEN cargo_id             IS NOT NULL THEN 1 ELSE 0 END
       + CASE WHEN archivo_ruta         IS NOT NULL THEN 1 ELSE 0 END) <= 1)
);
COMMENT ON TABLE  matrices.valor_celda IS 'CIERRE DE ABIERTO-29: se adopta la OPCIÓN B del MER §15.2, valor por celda con columnas tipadas, y no la opción A de documento JSON. El MER recomendaba la B «salvo que el motor sea PostgreSQL», y DEC-041 registró la A como consecuencia de haber elegido PostgreSQL. Se revisa esa consecuencia por tres razones: el volumen estimado —120 000 filas— es trivial para PostgreSQL y no sostiene el argumento de rendimiento; los disparadores de validación que la opción A exigía son estrictamente más débiles que una clave foránea, porque son procedimentales y no participan en el planificador; y el propio MER señala que «la integridad referencial de los valores de catálogo es lo que decide», que es el criterio de DEC-018 y DEC-027. La contrapartida asumida es que reconstruir una fila completa exige un pivote.';
COMMENT ON COLUMN matrices.valor_celda.fila_matriz_id IS 'Fila a la que pertenece la celda.';
COMMENT ON COLUMN matrices.valor_celda.columna_matriz_id IS 'Columna a la que pertenece la celda.';
COMMENT ON COLUMN matrices.valor_celda.valor_texto IS 'Valor cuando el tipo de la columna es TEXTO.';
COMMENT ON COLUMN matrices.valor_celda.valor_numero IS 'Valor cuando el tipo es ENTERO o DECIMAL.';
COMMENT ON COLUMN matrices.valor_celda.valor_fecha IS 'Valor cuando el tipo es FECHA.';
COMMENT ON COLUMN matrices.valor_celda.valor_booleano IS 'Valor cuando el tipo es BOOLEANO.';
COMMENT ON COLUMN matrices.valor_celda.elemento_catalogo_id IS 'Valor cuando el tipo es SELECCION_DE_CATALOGO. Clave foránea REAL: por eso los reportes por nivel de riesgo o por estado de cambio agrupan de forma fiable (CU-118-B).';
COMMENT ON COLUMN matrices.valor_celda.cargo_id IS 'Valor cuando el tipo es SELECCION_DE_CARGO. Clave foránea al catálogo de cargos, condición para que el cruce de la matriz de riesgos con la de EPP por cargo cuadre (CU-118-B FA-02, CU-084 FE-01).';
COMMENT ON COLUMN matrices.valor_celda.archivo_ruta IS 'Clave del objeto cuando el tipo es ARCHIVO, por ejemplo la evidencia fotográfica del listado maestro (RF-SST-16).';
COMMENT ON COLUMN matrices.valor_celda.archivo_nombre_original IS 'Nombre original del archivo de la celda.';
COMMENT ON COLUMN matrices.valor_celda.archivo_hash IS 'Huella SHA-256 del archivo de la celda.';

CREATE INDEX ix_celda_columna_texto    ON matrices.valor_celda (columna_matriz_id, valor_texto);
CREATE INDEX ix_celda_columna_catalogo ON matrices.valor_celda (columna_matriz_id, elemento_catalogo_id) WHERE elemento_catalogo_id IS NOT NULL;
CREATE INDEX ix_celda_columna_cargo    ON matrices.valor_celda (columna_matriz_id, cargo_id) WHERE cargo_id IS NOT NULL;
COMMENT ON INDEX matrices.ix_celda_columna_texto IS 'Filtro y agrupación por una columna de texto en el generador de reportes (CU-118-B).';
COMMENT ON INDEX matrices.ix_celda_columna_catalogo IS 'Agrupación por valor de catálogo: distribución de riesgos por nivel (CU-084 FA-03).';
COMMENT ON INDEX matrices.ix_celda_columna_cargo IS 'Cruce de matrices por cargo (CU-118-B FA-02).';

CREATE TABLE matrices.importacion_matriz (
    id                   bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    definicion_matriz_id bigint       NOT NULL REFERENCES matrices.definicion_matriz(id) ON DELETE RESTRICT,
    archivo_ruta         varchar(512) NOT NULL,
    archivo_nombre_original varchar(255) NOT NULL,
    filas_validas        integer      NOT NULL DEFAULT 0,
    filas_con_error      integer      NOT NULL DEFAULT 0,
    filas_duplicadas     integer      NOT NULL DEFAULT 0,
    filas_incorporadas   integer      NOT NULL DEFAULT 0,
    estado               varchar(20)  NOT NULL DEFAULT 'EN_PREVISUALIZACION',
    ejecutada_por        bigint       REFERENCES seguridad.cuenta_acceso(id) ON DELETE RESTRICT,
    iniciada_en          timestamptz  NOT NULL DEFAULT now(),
    CONSTRAINT ck_importacion_estado CHECK (estado IN ('EN_PREVISUALIZACION','CONFIRMADA','DESCARTADA','FALLIDA')),
    CONSTRAINT ck_importacion_contadores CHECK (filas_validas >= 0 AND filas_con_error >= 0 AND filas_duplicadas >= 0 AND filas_incorporadas >= 0)
);
COMMENT ON TABLE  matrices.importacion_matriz IS 'Importación de datos históricos desde Excel (RF-HOJ-03, CU-113). LA PREVISUALIZACIÓN SE PERSISTE (DEC-038): una previsualización en sesión se pierde al expirar a los treinta minutos (RF-USR-10) y obliga a repetir la carga de un archivo grande; además RN-07 exige auditar la importación con su origen.';
COMMENT ON COLUMN matrices.importacion_matriz.id IS 'Clave primaria técnica.';
COMMENT ON COLUMN matrices.importacion_matriz.definicion_matriz_id IS 'Matriz destino.';
COMMENT ON COLUMN matrices.importacion_matriz.archivo_ruta IS 'Archivo Excel de origen, conservado para trazabilidad (CU-113 paso 8).';
COMMENT ON COLUMN matrices.importacion_matriz.archivo_nombre_original IS 'Nombre del archivo cargado.';
COMMENT ON COLUMN matrices.importacion_matriz.filas_validas IS 'Filas interpretadas sin error.';
COMMENT ON COLUMN matrices.importacion_matriz.filas_con_error IS 'Filas marcadas como problemáticas en la previsualización.';
COMMENT ON COLUMN matrices.importacion_matriz.filas_duplicadas IS 'Filas que quedarían duplicadas respecto de los datos existentes (CU-113 FE-03).';
COMMENT ON COLUMN matrices.importacion_matriz.filas_incorporadas IS 'Filas que el administrador confirmó tras la previsualización obligatoria.';
COMMENT ON COLUMN matrices.importacion_matriz.estado IS 'EN_PREVISUALIZACION hasta que el administrador confirma o descarta.';
COMMENT ON COLUMN matrices.importacion_matriz.ejecutada_por IS 'Cuenta administradora que ejecutó la importación.';
COMMENT ON COLUMN matrices.importacion_matriz.iniciada_en IS 'Instante de inicio de la importación.';

-- ---------------------------------------------------------------------------
-- Esquema firma (MER §16)
-- ---------------------------------------------------------------------------
CREATE TABLE firma.solicitud_firma (
    id                   bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    documento_tipo       varchar(30)  NOT NULL,
    documento_id         bigint       NOT NULL,
    estado               varchar(25)  NOT NULL DEFAULT 'PENDIENTE_DE_FIRMA',
    orden_secuencial     boolean      NOT NULL DEFAULT false,
    enviada_en           timestamptz  NOT NULL DEFAULT now(),
    enviada_por          bigint       REFERENCES seguridad.cuenta_acceso(id) ON DELETE RESTRICT,
    referencia_proveedor varchar(200),
    detalle_fallo        varchar(1000),
    CONSTRAINT ck_solicitud_firma_tipo CHECK (documento_tipo IN ('CONTRATO','DOCUMENTO_EMPLEADO','ACTA_REUNION','SANCION_COMUNICADO','COMUNICADO_MEDICO')),
    CONSTRAINT ck_solicitud_firma_estado CHECK (estado IN ('PENDIENTE_DE_FIRMA','FIRMADO','RECHAZADO','CANCELADA_POR_RETIRO','FALLIDA'))
);
COMMENT ON TABLE  firma.solicitud_firma IS 'Documento puesto en circulación para su firma (RF-FIR-01, CU-122). El proveedor se integra como adaptador detrás de un puerto: el dominio conoce el concepto de solicitud de firma y de evidencia, no a Viafirma. La referencia al documento es POLIMÓRFICA, como en la auditoría: una FK obligaría a cinco columnas nulas o a cinco tablas de solicitud.';
COMMENT ON COLUMN firma.solicitud_firma.id IS 'Clave primaria técnica.';
COMMENT ON COLUMN firma.solicitud_firma.documento_tipo IS 'Tipo del documento firmable.';
COMMENT ON COLUMN firma.solicitud_firma.documento_id IS 'Identificador del documento dentro de su tipo. Sin clave foránea por ser polimórfico.';
COMMENT ON COLUMN firma.solicitud_firma.estado IS 'CANCELADA_POR_RETIRO es automático y NO bloquea el retiro: las firmas pendientes se cancelan como cualquier otro proceso en curso (RN-14, DEC-009).';
COMMENT ON COLUMN firma.solicitud_firma.orden_secuencial IS 'Si los firmantes deben firmar en secuencia. Cuando es verdadero, cada firmante se habilita solo al firmar el anterior (CU-123 FA-03).';
COMMENT ON COLUMN firma.solicitud_firma.enviada_en IS 'Instante del envío al proveedor.';
COMMENT ON COLUMN firma.solicitud_firma.enviada_por IS 'Cuenta administradora que envió el documento a firma.';
COMMENT ON COLUMN firma.solicitud_firma.referencia_proveedor IS 'Identificador en el sistema del proveedor. Es lo que permite verificar el estado antes de dar una firma por fallida, y así no solicitar dos veces una ya aplicada (INV-FIR-06, CU-123 FE-03).';
COMMENT ON COLUMN firma.solicitud_firma.detalle_fallo IS 'Detalle del fallo de comunicación. Un fallo no deja el documento marcado como pendiente: un documento en circulación que el proveedor nunca recibió dejaría al administrador esperando una firma que nadie va a solicitar (CU-122 FE-03).';

CREATE UNIQUE INDEX uq_solicitud_firma_vigente ON firma.solicitud_firma (documento_tipo, documento_id) WHERE estado = 'PENDIENTE_DE_FIRMA';
COMMENT ON INDEX firma.uq_solicitud_firma_vigente IS 'INV-FIR-01: no existen dos solicitudes vigentes sobre el mismo documento (CU-122 FE-04).';

CREATE TABLE firma.firmante (
    id                        bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    solicitud_firma_id        bigint       NOT NULL REFERENCES firma.solicitud_firma(id) ON DELETE RESTRICT,
    cuenta_acceso_id          bigint       NOT NULL REFERENCES seguridad.cuenta_acceso(id) ON DELETE RESTRICT,
    orden                     smallint     NOT NULL DEFAULT 1,
    estado                    varchar(15)  NOT NULL DEFAULT 'PENDIENTE',
    notificado_en             timestamptz,
    evidencia_identidad       varchar(300),
    evidencia_fecha_hora      timestamptz,
    evidencia_datos_proveedor jsonb,
    evidencia_huella_documento char(64),
    motivo_rechazo            varchar(1000),
    CONSTRAINT uq_firmante_cuenta UNIQUE (solicitud_firma_id, cuenta_acceso_id),
    CONSTRAINT uq_firmante_orden  UNIQUE (solicitud_firma_id, orden),
    CONSTRAINT ck_firmante_estado CHECK (estado IN ('PENDIENTE','FIRMADO','RECHAZADO','CANCELADO')),
    CONSTRAINT ck_firmante_orden  CHECK (orden >= 1),
    CONSTRAINT ck_firmante_firmado  CHECK ((estado = 'FIRMADO')   = (evidencia_fecha_hora IS NOT NULL)),
    CONSTRAINT ck_firmante_rechazo  CHECK ((estado = 'RECHAZADO') = (motivo_rechazo IS NOT NULL))
);
COMMENT ON TABLE  firma.firmante IS 'Firmante de una solicitud, con su orden, su estado y su evidencia embebida (RF-FIR-02). LAS COLUMNAS DE EVIDENCIA NO SE ACTUALIZAN JAMÁS (INV-FIR-11): un sistema que permitiera editar la fecha o la identidad de un firmante convertiría todas sus firmas en irrelevantes, incluidas las correctas. El privilegio UPDATE se revoca al rol de aplicación. Un empleado retirado no puede ser firmante (RN-11, CU-122 FE-02).';
COMMENT ON COLUMN firma.firmante.id IS 'Clave primaria técnica.';
COMMENT ON COLUMN firma.firmante.solicitud_firma_id IS 'Solicitud a la que pertenece.';
COMMENT ON COLUMN firma.firmante.cuenta_acceso_id IS 'Cuenta que debe firmar. Se referencia la cuenta y no el empleado porque el administrador también firma y su cuenta puede no estar asociada a un empleado.';
COMMENT ON COLUMN firma.firmante.orden IS 'Posición en la secuencia, cuando la solicitud exige orden.';
COMMENT ON COLUMN firma.firmante.estado IS 'Un documento con varios firmantes solo queda firmado cuando todos han firmado (CU-123 criterio 4).';
COMMENT ON COLUMN firma.firmante.notificado_en IS 'Instante de la notificación. Un reenvío no genera solicitud nueva ni invalida la existente (CU-122 FA-03).';
COMMENT ON COLUMN firma.firmante.evidencia_identidad IS 'Identidad acreditada por el proveedor. INMUTABLE.';
COMMENT ON COLUMN firma.firmante.evidencia_fecha_hora IS 'Fecha y hora de la firma reportadas por el proveedor. INMUTABLE. Ligada al estado por CHECK (INV-FTE-01).';
COMMENT ON COLUMN firma.firmante.evidencia_datos_proveedor IS 'Datos adicionales de trazabilidad en el formato del proveedor. Se conservan en JSONB porque su estructura depende del proveedor, aún sin confirmar (RF-FIR-03). INMUTABLE.';
COMMENT ON COLUMN firma.firmante.evidencia_huella_documento IS 'Huella SHA-256 del documento firmado, que permite verificar que no fue alterado después. INMUTABLE.';
COMMENT ON COLUMN firma.firmante.motivo_rechazo IS 'Motivo del rechazo, obligatorio por CHECK (INV-FTE-02). El rechazo conserva su motivo y no elimina la solicitud (CU-123 FA-01).';
-- ============================================================================
-- Esquema capacitaciones (MER §17)
-- ============================================================================

CREATE TABLE capacitaciones.actividad (
    id           bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    nombre       varchar(200) NOT NULL,
    descripcion  varchar(1000),
    tipo_plan    varchar(20)  NOT NULL,
    anio         smallint     NOT NULL,
    publico_tipo varchar(25)  NOT NULL,
    estado       varchar(25)  NOT NULL DEFAULT 'PROGRAMADA',
    CONSTRAINT ck_actividad_plan    CHECK (tipo_plan IN ('SST','TALENTO_HUMANO')),
    CONSTRAINT ck_actividad_publico CHECK (publico_tipo IN ('TODOS','POR_CARGO','POR_AREA','EMPLEADOS_ESPECIFICOS')),
    CONSTRAINT ck_actividad_estado  CHECK (estado IN ('PROGRAMADA','EJECUTADA','VENCIDA_SIN_EJECUTAR')),
    CONSTRAINT ck_actividad_anio    CHECK (anio BETWEEN 2000 AND 2200)
);
COMMENT ON TABLE  capacitaciones.actividad IS 'Actividad o capacitación de un plan anual (RF-CAP-01). Los dos planes comparten toda la funcionalidad y se distinguen por tipo_plan: el Plan de Trabajo Anual del SG-SST no requiere mecanismo propio, es este mismo con tipo SST (RF-SST-02).';
COMMENT ON COLUMN capacitaciones.actividad.id IS 'Clave primaria técnica.';
COMMENT ON COLUMN capacitaciones.actividad.nombre IS 'Nombre de la actividad.';
COMMENT ON COLUMN capacitaciones.actividad.descripcion IS 'Tema de la actividad, insumo del cronograma del Formato de Actividades SST (Anexo F).';
COMMENT ON COLUMN capacitaciones.actividad.tipo_plan IS 'SST o Talento Humano. Los calendarios y los porcentajes de ejecución son independientes por plan (RF-CAP-02, RF-CAP-03).';
COMMENT ON COLUMN capacitaciones.actividad.anio IS 'Año del plan.';
COMMENT ON COLUMN capacitaciones.actividad.publico_tipo IS 'Criterio de resolución de destinatarios. Se resuelve tomando solo empleados activos (RN-11, CU-071 paso 6). POR_AREA se resuelve contra el área del cargo, en coherencia con RN-21.';
COMMENT ON COLUMN capacitaciones.actividad.estado IS 'VENCIDA_SIN_EJECUTAR identifica por separado las actividades que el periodo dejó atrás (CU-083 criterio 4).';

CREATE INDEX ix_actividad_plan_anio ON capacitaciones.actividad (tipo_plan, anio);
COMMENT ON INDEX capacitaciones.ix_actividad_plan_anio IS 'Calendario anual por plan (CU-072) y porcentaje de ejecución (CU-083).';

CREATE TABLE capacitaciones.actividad_cargo (
    actividad_id bigint NOT NULL REFERENCES capacitaciones.actividad(id) ON DELETE RESTRICT,
    cargo_id     bigint NOT NULL REFERENCES empleados.cargo(id) ON DELETE RESTRICT,
    PRIMARY KEY (actividad_id, cargo_id)
);
COMMENT ON TABLE  capacitaciones.actividad_cargo IS 'Asociación N—N: cargos que definen el público objetivo cuando este es por cargo (CU-071 FA-03).';
COMMENT ON COLUMN capacitaciones.actividad_cargo.actividad_id IS 'Actividad cuyo público se define.';
COMMENT ON COLUMN capacitaciones.actividad_cargo.cargo_id IS 'Cargo convocado.';

CREATE TABLE capacitaciones.destinatario_actividad (
    actividad_id bigint NOT NULL REFERENCES capacitaciones.actividad(id) ON DELETE RESTRICT,
    empleado_id  bigint NOT NULL REFERENCES empleados.empleado(id) ON DELETE RESTRICT,
    PRIMARY KEY (actividad_id, empleado_id)
);
COMMENT ON TABLE  capacitaciones.destinatario_actividad IS 'Asociación N—N: destinatarios resueltos al programar la actividad (CU-071 paso 6). Se materializan para que el listado de convocados que no asistieron (CU-078 paso 3) siga siendo correcto aunque el cargo de un empleado cambie después.';
COMMENT ON COLUMN capacitaciones.destinatario_actividad.actividad_id IS 'Actividad a la que se convoca.';
COMMENT ON COLUMN capacitaciones.destinatario_actividad.empleado_id IS 'Empleado convocado.';

CREATE TABLE capacitaciones.sesion_actividad (
    id             bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    actividad_id   bigint       NOT NULL REFERENCES capacitaciones.actividad(id) ON DELETE RESTRICT,
    mes            smallint     NOT NULL,
    fecha          date,
    ventana_inicio timestamptz,
    ventana_fin    timestamptz,
    codigo_qr      varchar(64),
    qr_vigente     boolean      NOT NULL DEFAULT true,
    estado         varchar(15)  NOT NULL DEFAULT 'PROGRAMADA',
    observaciones  varchar(1000),
    CONSTRAINT uq_sesion_actividad_mes UNIQUE (actividad_id, mes),
    CONSTRAINT uq_sesion_codigo_qr     UNIQUE (codigo_qr),
    CONSTRAINT ck_sesion_mes     CHECK (mes BETWEEN 1 AND 12),
    CONSTRAINT ck_sesion_estado  CHECK (estado IN ('PROGRAMADA','EJECUTADA')),
    CONSTRAINT ck_sesion_ventana CHECK (ventana_fin IS NULL OR ventana_inicio IS NULL OR ventana_fin >= ventana_inicio)
);
COMMENT ON TABLE  capacitaciones.sesion_actividad IS 'Sesión mensual de una actividad. Una actividad recurrente genera una sesión por mes, cada una con SU PROPIO QR: un único código para todas permitiría confirmar asistencia a la sesión equivocada y haría inservible el registro (CU-073).';
COMMENT ON COLUMN capacitaciones.sesion_actividad.id IS 'Clave primaria técnica.';
COMMENT ON COLUMN capacitaciones.sesion_actividad.actividad_id IS 'Actividad a la que pertenece.';
COMMENT ON COLUMN capacitaciones.sesion_actividad.mes IS 'Mes programado, de 1 a 12 (RF-CAP-01).';
COMMENT ON COLUMN capacitaciones.sesion_actividad.fecha IS 'Fecha concreta de la sesión, cuando se conoce.';
COMMENT ON COLUMN capacitaciones.sesion_actividad.ventana_inicio IS 'Inicio de la ventana de validez del registro por QR (RF-CAP-10).';
COMMENT ON COLUMN capacitaciones.sesion_actividad.ventana_fin IS 'Fin de la ventana (INV-ACT-04). Fuera de ella la asistencia solo puede registrarla el administrador: la restricción de RF-CAP-10 aplica al empleado, no al administrador (CU-079 FA-02).';
COMMENT ON COLUMN capacitaciones.sesion_actividad.codigo_qr IS 'Identificador único e irrepetible del enlace de confirmación. INV-SES-A-01: el QR de una sesión no sirve para otra.';
COMMENT ON COLUMN capacitaciones.sesion_actividad.qr_vigente IS 'Falso cuando el código fue regenerado por haberse difundido indebidamente; las asistencias ya registradas se conservan (CU-073 FA-01).';
COMMENT ON COLUMN capacitaciones.sesion_actividad.estado IS 'PROGRAMADA o EJECUTADA. Cargar evidencias la marca como ejecutada (CU-080 paso 5).';
COMMENT ON COLUMN capacitaciones.sesion_actividad.observaciones IS 'Observaciones de la ejecución (RF-CAP-07).';

CREATE TABLE capacitaciones.evidencia_sesion (
    id                      bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    sesion_actividad_id     bigint       NOT NULL REFERENCES capacitaciones.sesion_actividad(id) ON DELETE RESTRICT,
    archivo_ruta            varchar(512) NOT NULL,
    archivo_nombre_original varchar(255) NOT NULL,
    archivo_formato         varchar(6)   NOT NULL,
    archivo_tamano_bytes    bigint       NOT NULL,
    archivo_hash            char(64)     NOT NULL,
    descripcion             varchar(500),
    estado                  varchar(20)  NOT NULL DEFAULT 'VISIBLE',
    cargada_en              timestamptz  NOT NULL DEFAULT now(),
    CONSTRAINT ck_evidencia_sesion_estado  CHECK (estado IN ('VISIBLE','RETIRADO_DE_VISTA')),
    CONSTRAINT ck_evidencia_sesion_formato CHECK (archivo_formato IN ('PDF','JPG','PNG'))
);
COMMENT ON TABLE  capacitaciones.evidencia_sesion IS 'Evidencias fotográficas de la ejecución (RF-CAP-07). Retirarlas de la vista las conserva (CU-080 FA-02, RN-19). Toda este contexto produce la evidencia que se revisa en una auditoría del SG-SST, y por eso ninguna se elimina.';
COMMENT ON COLUMN capacitaciones.evidencia_sesion.id IS 'Clave primaria técnica.';
COMMENT ON COLUMN capacitaciones.evidencia_sesion.sesion_actividad_id IS 'Sesión documentada.';
COMMENT ON COLUMN capacitaciones.evidencia_sesion.archivo_ruta IS 'Clave del objeto en el almacenamiento (criterio C9).';
COMMENT ON COLUMN capacitaciones.evidencia_sesion.archivo_nombre_original IS 'Nombre original del archivo.';
COMMENT ON COLUMN capacitaciones.evidencia_sesion.archivo_formato IS 'Formato de la evidencia.';
COMMENT ON COLUMN capacitaciones.evidencia_sesion.archivo_tamano_bytes IS 'Tamaño en bytes.';
COMMENT ON COLUMN capacitaciones.evidencia_sesion.archivo_hash IS 'Huella SHA-256.';
COMMENT ON COLUMN capacitaciones.evidencia_sesion.descripcion IS 'Descripción de la evidencia.';
COMMENT ON COLUMN capacitaciones.evidencia_sesion.estado IS 'Eliminación lógica de la evidencia.';
COMMENT ON COLUMN capacitaciones.evidencia_sesion.cargada_en IS 'Instante de la carga.';

CREATE TABLE capacitaciones.cuestionario (
    id             bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    actividad_id   bigint       NOT NULL REFERENCES capacitaciones.actividad(id) ON DELETE RESTRICT,
    numero_version smallint     NOT NULL DEFAULT 1,
    puntaje_minimo numeric(5,2),
    vigente        boolean      NOT NULL DEFAULT true,
    creado_en      timestamptz  NOT NULL DEFAULT now(),
    CONSTRAINT uq_cuestionario_version UNIQUE (actividad_id, numero_version),
    CONSTRAINT ck_cuestionario_numero  CHECK (numero_version >= 1),
    CONSTRAINT ck_cuestionario_puntaje CHECK (puntaje_minimo IS NULL OR puntaje_minimo BETWEEN 0 AND 100)
);
COMMENT ON TABLE  capacitaciones.cuestionario IS 'Cuestionario opcional de una actividad (RF-CAP-06). numero_version ES LO QUE HACE INTERPRETABLE UN RESULTADO ANTIGUO (INV-CUE-04): sin ella, un puntaje de 7 sobre 10 no diría nada, porque no se sabría sobre qué preguntas se obtuvo.';
COMMENT ON COLUMN capacitaciones.cuestionario.id IS 'Clave primaria técnica.';
COMMENT ON COLUMN capacitaciones.cuestionario.actividad_id IS 'Actividad a la que pertenece.';
COMMENT ON COLUMN capacitaciones.cuestionario.numero_version IS 'Versión del cuestionario. Modificar uno ya respondido crea una versión nueva y conserva la anterior.';
COMMENT ON COLUMN capacitaciones.cuestionario.puntaje_minimo IS 'Puntaje mínimo de aprobación, opcional. Un resultado por debajo se registra tal cual y no invalida la asistencia: qué hacer ante él es decisión del administrador, no del sistema (CU-077 FA-02).';
COMMENT ON COLUMN capacitaciones.cuestionario.vigente IS 'Versión que se presenta a quienes aún no han respondido.';
COMMENT ON COLUMN capacitaciones.cuestionario.creado_en IS 'Instante de creación de la versión.';

CREATE UNIQUE INDEX uq_cuestionario_vigente ON capacitaciones.cuestionario (actividad_id) WHERE vigente;
COMMENT ON INDEX capacitaciones.uq_cuestionario_vigente IS 'Una sola versión vigente por actividad.';

CREATE TABLE capacitaciones.pregunta_quiz (
    id              bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    cuestionario_id bigint        NOT NULL REFERENCES capacitaciones.cuestionario(id) ON DELETE RESTRICT,
    enunciado       varchar(1000) NOT NULL,
    orden           smallint      NOT NULL DEFAULT 0,
    CONSTRAINT uq_pregunta_orden UNIQUE (cuestionario_id, orden)
);
COMMENT ON TABLE  capacitaciones.pregunta_quiz IS 'Preguntas del cuestionario. La cardinalidad mínima de INV-CUE-02 —al menos dos opciones por pregunta— no es expresable como restricción de tabla y se verifica en el dominio; la unicidad de la opción correcta sí lo es.';
COMMENT ON COLUMN capacitaciones.pregunta_quiz.id IS 'Clave primaria técnica.';
COMMENT ON COLUMN capacitaciones.pregunta_quiz.cuestionario_id IS 'Cuestionario al que pertenece.';
COMMENT ON COLUMN capacitaciones.pregunta_quiz.enunciado IS 'Texto de la pregunta.';
COMMENT ON COLUMN capacitaciones.pregunta_quiz.orden IS 'Orden de presentación.';

CREATE TABLE capacitaciones.opcion_pregunta (
    id               bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    pregunta_quiz_id bigint       NOT NULL REFERENCES capacitaciones.pregunta_quiz(id) ON DELETE RESTRICT,
    texto            varchar(500) NOT NULL,
    es_correcta      boolean      NOT NULL DEFAULT false,
    orden            smallint     NOT NULL DEFAULT 0,
    CONSTRAINT uq_opcion_orden UNIQUE (pregunta_quiz_id, orden)
);
COMMENT ON TABLE  capacitaciones.opcion_pregunta IS 'Opciones de respuesta con la marca de cuál es correcta. Sin la respuesta correcta señalada el resultado no puede calificarse (CU-076 FE-01).';
COMMENT ON COLUMN capacitaciones.opcion_pregunta.id IS 'Clave primaria técnica.';
COMMENT ON COLUMN capacitaciones.opcion_pregunta.pregunta_quiz_id IS 'Pregunta a la que pertenece.';
COMMENT ON COLUMN capacitaciones.opcion_pregunta.texto IS 'Texto de la opción.';
COMMENT ON COLUMN capacitaciones.opcion_pregunta.es_correcta IS 'Verdadero en la única opción correcta de la pregunta.';
COMMENT ON COLUMN capacitaciones.opcion_pregunta.orden IS 'Orden de presentación.';

CREATE UNIQUE INDEX uq_opcion_una_correcta ON capacitaciones.opcion_pregunta (pregunta_quiz_id) WHERE es_correcta;
COMMENT ON INDEX capacitaciones.uq_opcion_una_correcta IS 'Parte expresable de INV-CUE-02: exactamente una opción correcta por pregunta.';

CREATE TABLE capacitaciones.asistencia_actividad (
    id                   bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    sesion_actividad_id  bigint       NOT NULL REFERENCES capacitaciones.sesion_actividad(id) ON DELETE RESTRICT,
    empleado_id          bigint       NOT NULL REFERENCES empleados.empleado(id) ON DELETE RESTRICT,
    periodo_laboral_id   bigint       NOT NULL REFERENCES empleados.periodo_laboral(id) ON DELETE RESTRICT,
    registrada_en        timestamptz  NOT NULL DEFAULT now(),
    origen               varchar(25)  NOT NULL,
    adicional_al_publico boolean      NOT NULL DEFAULT false,
    registrada_por       bigint       REFERENCES seguridad.cuenta_acceso(id) ON DELETE RESTRICT,
    motivo_registro_manual varchar(500),
    cuestionario_id      bigint       REFERENCES capacitaciones.cuestionario(id) ON DELETE RESTRICT,
    puntaje              numeric(5,2),
    aprueba_minimo       boolean,
    respondido_en        timestamptz,
    CONSTRAINT uq_asistencia_sesion_empleado UNIQUE (sesion_actividad_id, empleado_id),
    CONSTRAINT ck_asistencia_origen  CHECK (origen IN ('CONFIRMADO_POR_QR','REGISTRADO_MANUALMENTE')),
    CONSTRAINT ck_asistencia_manual  CHECK (origen = 'CONFIRMADO_POR_QR' OR registrada_por IS NOT NULL),
    CONSTRAINT ck_asistencia_puntaje CHECK (puntaje IS NULL OR puntaje BETWEEN 0 AND 100),
    CONSTRAINT ck_asistencia_quiz    CHECK ((respondido_en IS NULL) = (puntaje IS NULL))
);
COMMENT ON TABLE  capacitaciones.asistencia_actividad IS 'Asistencia de un empleado a una sesión, con el resultado del quiz embebido. La identidad la aporta la sesión autenticada, no datos digitados: sin autenticación bastaría reenviar el correo para que un tercero confirmara por otro (RF-CAP-05, DEC-013). Las tres columnas de resultado son NULAS mientras el quiz no se responda: ABANDONAR EL QUIZ NO BORRA LA ASISTENCIA (INV-ASI-A-06).';
COMMENT ON COLUMN capacitaciones.asistencia_actividad.id IS 'Clave primaria técnica.';
COMMENT ON COLUMN capacitaciones.asistencia_actividad.sesion_actividad_id IS 'Sesión a la que se asistió.';
COMMENT ON COLUMN capacitaciones.asistencia_actividad.empleado_id IS 'Empleado asistente.';
COMMENT ON COLUMN capacitaciones.asistencia_actividad.periodo_laboral_id IS 'Periodo laboral al que pertenece (criterio C7).';
COMMENT ON COLUMN capacitaciones.asistencia_actividad.registrada_en IS 'Fecha y hora del escaneo o del registro manual.';
COMMENT ON COLUMN capacitaciones.asistencia_actividad.origen IS 'Confirmada por QR o registrada manualmente. Tienen distinto valor probatorio y mostrarlas sin distinción haría imposible sustentar la evidencia ante una auditoría (INV-ASI-A-01, CU-078).';
COMMENT ON COLUMN capacitaciones.asistencia_actividad.adicional_al_publico IS 'Verdadero cuando el asistente no estaba convocado. Se registra en lugar de rechazarse: quien asiste es un asistente (CU-075 FA-01).';
COMMENT ON COLUMN capacitaciones.asistencia_actividad.registrada_por IS 'Cuenta administradora del registro manual. Excepción deliberada al criterio C8.';
COMMENT ON COLUMN capacitaciones.asistencia_actividad.motivo_registro_manual IS 'Motivo opcional del registro manual (CU-079 paso 3).';
COMMENT ON COLUMN capacitaciones.asistencia_actividad.cuestionario_id IS 'Versión del cuestionario respondida, que hace interpretable el puntaje.';
COMMENT ON COLUMN capacitaciones.asistencia_actividad.puntaje IS 'Puntaje obtenido, sobre cien. Nulo mientras el quiz no se responda.';
COMMENT ON COLUMN capacitaciones.asistencia_actividad.aprueba_minimo IS 'Resultado frente al mínimo. Nulo si el cuestionario no define mínimo: sin meta no hay contra qué comparar.';
COMMENT ON COLUMN capacitaciones.asistencia_actividad.respondido_en IS 'Instante en que se completó el cuestionario.';

CREATE INDEX ix_asistencia_empleado ON capacitaciones.asistencia_actividad (empleado_id);
CREATE INDEX ix_asistencia_sesion   ON capacitaciones.asistencia_actividad (sesion_actividad_id);
COMMENT ON INDEX capacitaciones.ix_asistencia_empleado IS 'Histórico de capacitaciones de un empleado (CU-078 FA-01, MER §19).';
COMMENT ON INDEX capacitaciones.ix_asistencia_sesion IS 'Resultados por sesión y convocados que no asistieron (CU-078).';

CREATE TABLE capacitaciones.respuesta_quiz (
    asistencia_actividad_id bigint NOT NULL REFERENCES capacitaciones.asistencia_actividad(id) ON DELETE RESTRICT,
    pregunta_quiz_id        bigint NOT NULL REFERENCES capacitaciones.pregunta_quiz(id) ON DELETE RESTRICT,
    opcion_pregunta_id      bigint NOT NULL REFERENCES capacitaciones.opcion_pregunta(id) ON DELETE RESTRICT,
    PRIMARY KEY (asistencia_actividad_id, pregunta_quiz_id)
);
COMMENT ON TABLE  capacitaciones.respuesta_quiz IS 'Colección: respuestas concretas del empleado, base del detalle que el administrador consulta (CU-078 paso 4).';
COMMENT ON COLUMN capacitaciones.respuesta_quiz.asistencia_actividad_id IS 'Asistencia a la que pertenece la respuesta.';
COMMENT ON COLUMN capacitaciones.respuesta_quiz.pregunta_quiz_id IS 'Pregunta respondida.';
COMMENT ON COLUMN capacitaciones.respuesta_quiz.opcion_pregunta_id IS 'Opción seleccionada. Si fue correcta se deduce de la opción, que es inmutable dentro de su versión de cuestionario.';

CREATE TABLE capacitaciones.capacitacion_externa (
    id                      bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    nombre                  varchar(200) NOT NULL,
    entidad_certificadora   varchar(200) NOT NULL,
    fecha                   date         NOT NULL,
    archivo_ruta            varchar(512),
    archivo_nombre_original varchar(255),
    archivo_formato         varchar(6),
    archivo_tamano_bytes    bigint,
    archivo_hash            char(64),
    CONSTRAINT ck_capacitacion_externa_formato CHECK (archivo_formato IS NULL OR archivo_formato IN ('PDF','JPG','PNG'))
);
COMMENT ON TABLE  capacitaciones.capacitacion_externa IS 'Capacitación dictada y certificada por un tercero, por ejemplo la ARL (RF-CAP-08). UN CERTIFICADO VENCIBLE PRODUCE ADEMÁS UNA FILA en documental.documento_empleado, para entrar al control de vencimientos (CU-081 FA-02): son dos filas en dos tablas, no una, porque la capacitación es un hecho y el certificado es un documento con vigencia.';
COMMENT ON COLUMN capacitaciones.capacitacion_externa.id IS 'Clave primaria técnica.';
COMMENT ON COLUMN capacitaciones.capacitacion_externa.nombre IS 'Nombre de la capacitación externa.';
COMMENT ON COLUMN capacitaciones.capacitacion_externa.entidad_certificadora IS 'Entidad que la dictó y certificó.';
COMMENT ON COLUMN capacitaciones.capacitacion_externa.fecha IS 'Fecha de realización.';
COMMENT ON COLUMN capacitaciones.capacitacion_externa.archivo_ruta IS 'Certificado general de la capacitación, cuando es colectivo. Nulo si cada participante tiene el suyo (CU-081 FA-01).';
COMMENT ON COLUMN capacitaciones.capacitacion_externa.archivo_nombre_original IS 'Nombre original del certificado general.';
COMMENT ON COLUMN capacitaciones.capacitacion_externa.archivo_formato IS 'Formato del certificado general.';
COMMENT ON COLUMN capacitaciones.capacitacion_externa.archivo_tamano_bytes IS 'Tamaño en bytes del certificado general.';
COMMENT ON COLUMN capacitaciones.capacitacion_externa.archivo_hash IS 'Huella SHA-256 del certificado general.';

CREATE TABLE capacitaciones.participante_capacitacion_externa (
    id                      bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    capacitacion_externa_id bigint       NOT NULL REFERENCES capacitaciones.capacitacion_externa(id) ON DELETE RESTRICT,
    empleado_id             bigint       NOT NULL REFERENCES empleados.empleado(id) ON DELETE RESTRICT,
    periodo_laboral_id      bigint       NOT NULL REFERENCES empleados.periodo_laboral(id) ON DELETE RESTRICT,
    archivo_ruta            varchar(512),
    archivo_nombre_original varchar(255),
    archivo_formato         varchar(6),
    archivo_tamano_bytes    bigint,
    archivo_hash            char(64),
    CONSTRAINT uq_participante_externa UNIQUE (capacitacion_externa_id, empleado_id),
    CONSTRAINT ck_participante_formato CHECK (archivo_formato IS NULL OR archivo_formato IN ('PDF','JPG','PNG'))
);
COMMENT ON TABLE  capacitaciones.participante_capacitacion_externa IS 'Participantes de una capacitación externa, con su certificado individual cuando lo hay (CU-081 FA-01). No se admite registrar una capacitación externa sin al menos un participante (CU-081 FE-01), regla de cardinalidad verificada en el dominio.';
COMMENT ON COLUMN capacitaciones.participante_capacitacion_externa.id IS 'Clave primaria técnica.';
COMMENT ON COLUMN capacitaciones.participante_capacitacion_externa.capacitacion_externa_id IS 'Capacitación externa.';
COMMENT ON COLUMN capacitaciones.participante_capacitacion_externa.empleado_id IS 'Empleado participante.';
COMMENT ON COLUMN capacitaciones.participante_capacitacion_externa.periodo_laboral_id IS 'Periodo laboral al que pertenece (criterio C7).';
COMMENT ON COLUMN capacitaciones.participante_capacitacion_externa.archivo_ruta IS 'Certificado individual del participante.';
COMMENT ON COLUMN capacitaciones.participante_capacitacion_externa.archivo_nombre_original IS 'Nombre original del certificado individual.';
COMMENT ON COLUMN capacitaciones.participante_capacitacion_externa.archivo_formato IS 'Formato del certificado individual.';
COMMENT ON COLUMN capacitaciones.participante_capacitacion_externa.archivo_tamano_bytes IS 'Tamaño en bytes.';
COMMENT ON COLUMN capacitaciones.participante_capacitacion_externa.archivo_hash IS 'Huella SHA-256.';

CREATE TABLE capacitaciones.induccion (
    id            bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    nombre        varchar(200) NOT NULL,
    url_contenido varchar(500),
    estado        varchar(15)  NOT NULL DEFAULT 'ACTIVO',
    CONSTRAINT ck_induccion_estado CHECK (estado IN ('ACTIVO','DESACTIVADO'))
);
COMMENT ON TABLE  capacitaciones.induccion IS 'Inducción con contenido en video y examen (RF-CAP-09, RF-SST-21). AGREGADO PROPIO y no actividad de capacitación (DEC-040): no tiene código QR, ni sesiones mensuales, ni ventana de validez, y modelarla como actividad dejaría en nulo la mitad de sus atributos. El video y el examen se elaboran en herramientas aparte: el sistema aporta el vínculo y el registro, no la autoría.';
COMMENT ON COLUMN capacitaciones.induccion.id IS 'Clave primaria técnica.';
COMMENT ON COLUMN capacitaciones.induccion.nombre IS 'Nombre de la inducción.';
COMMENT ON COLUMN capacitaciones.induccion.url_contenido IS 'Enlace al contenido en video y al material asociado, elaborados fuera del sistema.';
COMMENT ON COLUMN capacitaciones.induccion.estado IS 'Permite retirar una inducción sin borrar los resultados registrados.';

CREATE TABLE capacitaciones.resultado_induccion (
    id                 bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    induccion_id       bigint       NOT NULL REFERENCES capacitaciones.induccion(id) ON DELETE RESTRICT,
    empleado_id        bigint       NOT NULL REFERENCES empleados.empleado(id) ON DELETE RESTRICT,
    periodo_laboral_id bigint       NOT NULL REFERENCES empleados.periodo_laboral(id) ON DELETE RESTRICT,
    presentada_en      timestamptz  NOT NULL DEFAULT now(),
    puntaje            numeric(5,2),
    origen             varchar(20)  NOT NULL DEFAULT 'EMPLEADO',
    registrado_por     bigint       REFERENCES seguridad.cuenta_acceso(id) ON DELETE RESTRICT,
    CONSTRAINT uq_resultado_induccion UNIQUE (induccion_id, periodo_laboral_id),
    CONSTRAINT ck_resultado_induccion_origen CHECK (origen IN ('EMPLEADO','REGISTRO_MANUAL')),
    CONSTRAINT ck_resultado_induccion_manual CHECK (origen = 'EMPLEADO' OR registrado_por IS NOT NULL),
    CONSTRAINT ck_resultado_induccion_puntaje CHECK (puntaje IS NULL OR puntaje BETWEEN 0 AND 100)
);
COMMENT ON TABLE  capacitaciones.resultado_induccion IS 'Resultado del examen de inducción (CU-082). LA UNICIDAD ES POR PERIODO LABORAL Y NO POR EMPLEADO (INV-IND-02): es lo que hace que un empleado que reingresa realice la inducción de nuevo, porque su resultado anterior pertenece al periodo archivado (RN-13).';
COMMENT ON COLUMN capacitaciones.resultado_induccion.id IS 'Clave primaria técnica.';
COMMENT ON COLUMN capacitaciones.resultado_induccion.induccion_id IS 'Inducción presentada.';
COMMENT ON COLUMN capacitaciones.resultado_induccion.empleado_id IS 'Empleado que la presentó.';
COMMENT ON COLUMN capacitaciones.resultado_induccion.periodo_laboral_id IS 'Periodo laboral al que pertenece el resultado.';
COMMENT ON COLUMN capacitaciones.resultado_induccion.presentada_en IS 'Instante de presentación del examen.';
COMMENT ON COLUMN capacitaciones.resultado_induccion.puntaje IS 'Puntaje obtenido en el examen de conocimiento.';
COMMENT ON COLUMN capacitaciones.resultado_induccion.origen IS 'Si lo registró el propio empleado o el administrador tras una inducción presencial (CU-082 FA-02).';
COMMENT ON COLUMN capacitaciones.resultado_induccion.registrado_por IS 'Cuenta administradora en el registro manual.';
-- ============================================================================
-- Esquema sst (MER §18)
-- PROTECCIÓN DE DATOS: las columnas marcadas como cifradas usan bytea con
-- pgcrypto (criterio C10). Son datos de salud, categoría sensible bajo el
-- artículo 5 de la Ley 1581 de 2012. Acceso exclusivo del administrador y toda
-- consulta auditada, incluidas las de solo lectura.
-- ============================================================================

CREATE TABLE sst.evaluacion_medica (
    id                       bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    empleado_id              bigint       NOT NULL REFERENCES empleados.empleado(id) ON DELETE RESTRICT,
    periodo_laboral_id       bigint       NOT NULL REFERENCES empleados.periodo_laboral(id) ON DELETE RESTRICT,
    tipo                     varchar(15)  NOT NULL,
    fecha                    date         NOT NULL,
    entidad_practica         varchar(200) NOT NULL,
    concepto_aptitud         bytea        NOT NULL,
    con_restricciones        boolean      NOT NULL DEFAULT false,
    recomendaciones          bytea,
    archivo_ruta             varchar(512),
    archivo_nombre_original  varchar(255),
    archivo_formato          varchar(6),
    archivo_tamano_bytes     bigint,
    archivo_hash             char(64),
    proxima_evaluacion_fecha date,
    excel_ruta               varchar(512),
    comunicado_ruta          varchar(512),
    comunicado_enviado_en    timestamptz,
    registrada_en            timestamptz  NOT NULL DEFAULT now(),
    CONSTRAINT ck_evaluacion_tipo    CHECK (tipo IN ('INGRESO','PERIODICA','RETIRO')),
    CONSTRAINT ck_evaluacion_proxima CHECK (proxima_evaluacion_fecha IS NULL OR proxima_evaluacion_fecha > fecha),
    CONSTRAINT ck_evaluacion_formato CHECK (archivo_formato IS NULL OR archivo_formato IN ('PDF','JPG','PNG'))
);
COMMENT ON TABLE  sst.evaluacion_medica IS 'Evaluación médica ocupacional (RF-SST-12, CU-091). El sistema REGISTRA el resultado, no lo emite: el concepto de aptitud lo determina el médico ocupacional. El artículo 2.2.4.6.13 del Decreto 1072 de 2015 obliga a conservar su concepto por un mínimo de veinte años desde el cese del vínculo; la conservación indefinida de RN-19 lo cubre con holgura. Se admite la evaluación DE RETIRO sobre un empleado ya retirado (CU-091 FE-02).';
COMMENT ON COLUMN sst.evaluacion_medica.id IS 'Clave primaria técnica.';
COMMENT ON COLUMN sst.evaluacion_medica.empleado_id IS 'Empleado evaluado.';
COMMENT ON COLUMN sst.evaluacion_medica.periodo_laboral_id IS 'Periodo laboral al que pertenece (criterio C7).';
COMMENT ON COLUMN sst.evaluacion_medica.tipo IS 'Ingreso, periódica o de retiro.';
COMMENT ON COLUMN sst.evaluacion_medica.fecha IS 'Fecha en que se practicó.';
COMMENT ON COLUMN sst.evaluacion_medica.entidad_practica IS 'Entidad médica que la practicó.';
COMMENT ON COLUMN sst.evaluacion_medica.concepto_aptitud IS 'Concepto emitido por el médico ocupacional. CIFRADO a nivel de columna (criterio C10, INV-EVM-08). De ahí el tipo bytea.';
COMMENT ON COLUMN sst.evaluacion_medica.con_restricciones IS 'Indicador no cifrado de que existen restricciones, para poder filtrar sin descifrar. El detalle va cifrado en recomendaciones.';
COMMENT ON COLUMN sst.evaluacion_medica.recomendaciones IS 'Recomendaciones y restricciones médicas. CIFRADO (criterio C10). Quedan asociadas al empleado para su seguimiento (CU-091 FA-03).';
COMMENT ON COLUMN sst.evaluacion_medica.archivo_ruta IS 'Soporte entregado por la entidad médica (criterio C9).';
COMMENT ON COLUMN sst.evaluacion_medica.archivo_nombre_original IS 'Nombre original del soporte.';
COMMENT ON COLUMN sst.evaluacion_medica.archivo_formato IS 'Formato del soporte.';
COMMENT ON COLUMN sst.evaluacion_medica.archivo_tamano_bytes IS 'Tamaño en bytes del soporte.';
COMMENT ON COLUMN sst.evaluacion_medica.archivo_hash IS 'Huella SHA-256 del soporte.';
COMMENT ON COLUMN sst.evaluacion_medica.proxima_evaluacion_fecha IS 'Fecha calculada según la periodicidad del profesiograma. ALIMENTA compartido.aviso_vencimiento_emitido con entidad_tipo EVALUACION_MEDICA, reutilizando el mismo motor de vencimientos que documentos y contratos (RF-NOT-04, DEC-013).';
COMMENT ON COLUMN sst.evaluacion_medica.excel_ruta IS 'Archivo Excel generado automáticamente (RF-SST-13, CU-092). Producto derivado: un fallo en su generación no pierde la evaluación.';
COMMENT ON COLUMN sst.evaluacion_medica.comunicado_ruta IS 'Documento Word con los resultados, enviado al empleado (RF-SST-14, CU-093).';
COMMENT ON COLUMN sst.evaluacion_medica.comunicado_enviado_en IS 'Instante del envío al correo registrado. Nulo si falló o el empleado no tiene correo; el documento queda registrado igualmente (CU-093 FE-01).';
COMMENT ON COLUMN sst.evaluacion_medica.registrada_en IS 'Instante del registro en el sistema.';

CREATE INDEX ix_evaluacion_empleado ON sst.evaluacion_medica (empleado_id, fecha DESC);
CREATE INDEX ix_evaluacion_proxima  ON sst.evaluacion_medica (proxima_evaluacion_fecha) WHERE proxima_evaluacion_fecha IS NOT NULL;
COMMENT ON INDEX sst.ix_evaluacion_empleado IS 'Histórico de evaluaciones de un empleado.';
COMMENT ON INDEX sst.ix_evaluacion_proxima IS 'Recorrido del motor de vencimientos para las alertas de exámenes médicos próximos (RF-NOT-04).';

CREATE TABLE sst.resultado_examen (
    id                  bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    evaluacion_medica_id bigint       NOT NULL REFERENCES sst.evaluacion_medica(id) ON DELETE RESTRICT,
    nombre_examen       varchar(200)  NOT NULL,
    resultado           bytea,
    observaciones       bytea,
    CONSTRAINT uq_resultado_examen UNIQUE (evaluacion_medica_id, nombre_examen)
);
COMMENT ON TABLE  sst.resultado_examen IS 'Resultado de cada examen practicado dentro de una evaluación. Columnas CIFRADAS (criterio C10).';
COMMENT ON COLUMN sst.resultado_examen.id IS 'Clave primaria técnica.';
COMMENT ON COLUMN sst.resultado_examen.evaluacion_medica_id IS 'Evaluación a la que pertenece.';
COMMENT ON COLUMN sst.resultado_examen.nombre_examen IS 'Nombre del examen, correspondiente al profesiograma del cargo.';
COMMENT ON COLUMN sst.resultado_examen.resultado IS 'Resultado del examen. CIFRADO.';
COMMENT ON COLUMN sst.resultado_examen.observaciones IS 'Observación clínica asociada. CIFRADO.';

CREATE TABLE sst.profesiograma (
    id                 bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    cargo_id           bigint        NOT NULL REFERENCES empleados.cargo(id) ON DELETE RESTRICT,
    peligros_asociados varchar(2000),
    aptitudes_exigidas varchar(2000),
    estado             varchar(15)   NOT NULL DEFAULT 'ACTIVO',
    CONSTRAINT uq_profesiograma_cargo UNIQUE (cargo_id),
    CONSTRAINT ck_profesiograma_estado CHECK (estado IN ('ACTIVO','DESACTIVADO'))
);
COMMENT ON TABLE  sst.profesiograma IS 'Profesiograma por cargo (RF-SST-11, CU-090). ENTIDAD PROPIA Y NO MATRIZ (DEC-040): sus exámenes requeridos son una lista anidada por cargo, con momento y periodicidad, que no encaja en una fila tabular; la §6.15 lo agrupó con las matrices por ser información estructurada, no por su forma. DESACTIVAR UN CARGO CONSERVA SU PROFESIOGRAMA (INV-PRO-03): los empleados que lo tuvieron conservan la trazabilidad de los exámenes que se les exigieron.';
COMMENT ON COLUMN sst.profesiograma.id IS 'Clave primaria técnica.';
COMMENT ON COLUMN sst.profesiograma.cargo_id IS 'Cargo al que corresponde. Único: un cargo tiene un solo profesiograma.';
COMMENT ON COLUMN sst.profesiograma.peligros_asociados IS 'Peligros del cargo que sustentan los exámenes definidos, derivados de la matriz de riesgos (CU-090 FA-01).';
COMMENT ON COLUMN sst.profesiograma.aptitudes_exigidas IS 'Aptitudes y requisitos exigidos por el cargo.';
COMMENT ON COLUMN sst.profesiograma.estado IS 'Permite retirar un profesiograma sin borrarlo.';

CREATE TABLE sst.examen_requerido (
    id                 bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    profesiograma_id   bigint       NOT NULL REFERENCES sst.profesiograma(id) ON DELETE RESTRICT,
    nombre             varchar(200) NOT NULL,
    momento            varchar(12)  NOT NULL,
    periodicidad_meses smallint,
    CONSTRAINT uq_examen_requerido UNIQUE (profesiograma_id, nombre, momento),
    CONSTRAINT ck_examen_momento      CHECK (momento IN ('INGRESO','PERIODICO','RETIRO')),
    CONSTRAINT ck_examen_periodicidad CHECK (periodicidad_meses IS NULL OR periodicidad_meses > 0),
    CONSTRAINT ck_examen_periodico    CHECK (momento <> 'PERIODICO' OR periodicidad_meses IS NOT NULL)
);
COMMENT ON TABLE  sst.examen_requerido IS 'Exámenes que el cargo exige, por momento y periodicidad (CU-090 paso 3). Permite a CU-091 presentar los exámenes correspondientes y calcular la fecha de la siguiente evaluación para el control de alertas (RF-NOT-04).';
COMMENT ON COLUMN sst.examen_requerido.id IS 'Clave primaria técnica.';
COMMENT ON COLUMN sst.examen_requerido.profesiograma_id IS 'Profesiograma al que pertenece.';
COMMENT ON COLUMN sst.examen_requerido.nombre IS 'Nombre del examen exigido.';
COMMENT ON COLUMN sst.examen_requerido.momento IS 'Ingreso, periódico o retiro.';
COMMENT ON COLUMN sst.examen_requerido.periodicidad_meses IS 'Obligatoria en los exámenes periódicos por CHECK: sin ella no puede programarse la siguiente evaluación.';

CREATE TABLE sst.archivo_profesiograma (
    id                      bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    profesiograma_id        bigint       NOT NULL REFERENCES sst.profesiograma(id) ON DELETE RESTRICT,
    numero                  smallint     NOT NULL,
    archivo_ruta            varchar(512) NOT NULL,
    archivo_nombre_original varchar(255) NOT NULL,
    archivo_formato         varchar(6)   NOT NULL,
    archivo_tamano_bytes    bigint       NOT NULL,
    archivo_hash            char(64)     NOT NULL,
    fecha_carga             timestamptz  NOT NULL DEFAULT now(),
    vigente                 boolean      NOT NULL DEFAULT true,
    CONSTRAINT uq_archivo_profesiograma UNIQUE (profesiograma_id, numero),
    CONSTRAINT ck_archivo_prof_numero  CHECK (numero >= 1),
    CONSTRAINT ck_archivo_prof_formato CHECK (archivo_formato IN ('PDF','DOCX','XLSX'))
);
COMMENT ON TABLE  sst.archivo_profesiograma IS 'Archivos del profesiograma por cargo, versionados (RF-SST-11).';
COMMENT ON COLUMN sst.archivo_profesiograma.id IS 'Clave primaria técnica.';
COMMENT ON COLUMN sst.archivo_profesiograma.profesiograma_id IS 'Profesiograma al que pertenece.';
COMMENT ON COLUMN sst.archivo_profesiograma.numero IS 'Consecutivo de la versión.';
COMMENT ON COLUMN sst.archivo_profesiograma.archivo_ruta IS 'Clave del objeto en el almacenamiento (criterio C9).';
COMMENT ON COLUMN sst.archivo_profesiograma.archivo_nombre_original IS 'Nombre original del archivo.';
COMMENT ON COLUMN sst.archivo_profesiograma.archivo_formato IS 'Formato del archivo del profesiograma.';
COMMENT ON COLUMN sst.archivo_profesiograma.archivo_tamano_bytes IS 'Tamaño en bytes.';
COMMENT ON COLUMN sst.archivo_profesiograma.archivo_hash IS 'Huella SHA-256.';
COMMENT ON COLUMN sst.archivo_profesiograma.fecha_carga IS 'Instante de la carga.';
COMMENT ON COLUMN sst.archivo_profesiograma.vigente IS 'Marca la versión actual.';

CREATE UNIQUE INDEX uq_archivo_profesiograma_vigente ON sst.archivo_profesiograma (profesiograma_id) WHERE vigente;
COMMENT ON INDEX sst.uq_archivo_profesiograma_vigente IS 'Un solo archivo vigente por profesiograma.';

CREATE TABLE sst.registro_salud (
    id                      bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    empleado_id             bigint       NOT NULL REFERENCES empleados.empleado(id) ON DELETE RESTRICT,
    periodo_laboral_id      bigint       NOT NULL REFERENCES empleados.periodo_laboral(id) ON DELETE RESTRICT,
    tipo                    varchar(20)  NOT NULL,
    fecha                   date         NOT NULL,
    descripcion             bytea        NOT NULL,
    resultado               bytea,
    archivo_ruta            varchar(512),
    archivo_nombre_original varchar(255),
    archivo_formato         varchar(6),
    archivo_tamano_bytes    bigint,
    archivo_hash            char(64),
    registrado_en           timestamptz  NOT NULL DEFAULT now(),
    CONSTRAINT ck_registro_salud_tipo    CHECK (tipo IN ('TAMIZAJE','VACUNACION','INDICADOR_DE_SALUD')),
    CONSTRAINT ck_registro_salud_formato CHECK (archivo_formato IS NULL OR archivo_formato IN ('PDF','JPG','PNG'))
);
COMMENT ON TABLE  sst.registro_salud IS 'Tamizajes, esquema de vacunación e indicadores de salud (RF-SST-22, CU-102). DATOS SENSIBLES DE MÁXIMA PROTECCIÓN (criterio C10, INV-RSA-01): acceso exclusivo del administrador, ningún empleado accede a la información de otro, y TODA consulta queda auditada, incluidas las de solo lectura. El consentimiento del titular debe estar documentado conforme al Decreto 1377 de 2013.';
COMMENT ON COLUMN sst.registro_salud.id IS 'Clave primaria técnica.';
COMMENT ON COLUMN sst.registro_salud.empleado_id IS 'Empleado al que corresponde.';
COMMENT ON COLUMN sst.registro_salud.periodo_laboral_id IS 'Periodo laboral al que pertenece (criterio C7).';
COMMENT ON COLUMN sst.registro_salud.tipo IS 'Tamizaje, dosis de vacunación o indicador de salud.';
COMMENT ON COLUMN sst.registro_salud.fecha IS 'Fecha del registro, base del seguimiento de la evolución (CU-102 FA-02).';
COMMENT ON COLUMN sst.registro_salud.descripcion IS 'Nombre del tamizaje, la vacuna o el indicador. CIFRADO: el solo nombre de un tamizaje puede revelar una condición de salud.';
COMMENT ON COLUMN sst.registro_salud.resultado IS 'Resultado o valor del indicador. CIFRADO.';
COMMENT ON COLUMN sst.registro_salud.archivo_ruta IS 'Evidencia entregada por la entidad de salud (criterio C9).';
COMMENT ON COLUMN sst.registro_salud.archivo_nombre_original IS 'Nombre original de la evidencia.';
COMMENT ON COLUMN sst.registro_salud.archivo_formato IS 'Formato de la evidencia.';
COMMENT ON COLUMN sst.registro_salud.archivo_tamano_bytes IS 'Tamaño en bytes.';
COMMENT ON COLUMN sst.registro_salud.archivo_hash IS 'Huella SHA-256.';
COMMENT ON COLUMN sst.registro_salud.registrado_en IS 'Instante del registro en el sistema.';

CREATE INDEX ix_registro_salud_empleado ON sst.registro_salud (empleado_id, tipo, fecha DESC);
COMMENT ON INDEX sst.ix_registro_salud_empleado IS 'Histórico de salud por tipo, para ver la evolución en el tiempo (CU-102 FA-02).';

CREATE TABLE sst.reunion (
    id     bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    fecha  date         NOT NULL,
    tema   varchar(300) NOT NULL,
    lugar  varchar(200),
    estado varchar(25)  NOT NULL DEFAULT 'ABIERTA_A_COMENTARIOS',
    CONSTRAINT ck_reunion_estado CHECK (estado IN ('ABIERTA_A_COMENTARIOS','CERRADA'))
);
COMMENT ON TABLE  sst.reunion IS 'Reunión cuyos comentarios sirven de insumo al acta (RF-SST-20). Generada el acta, deja de admitir comentarios nuevos para que el acta no quede desalineada de sus insumos (CU-100 FA-02).';
COMMENT ON COLUMN sst.reunion.id IS 'Clave primaria técnica.';
COMMENT ON COLUMN sst.reunion.fecha IS 'Fecha de celebración.';
COMMENT ON COLUMN sst.reunion.tema IS 'Tema tratado.';
COMMENT ON COLUMN sst.reunion.lugar IS 'Lugar de celebración.';
COMMENT ON COLUMN sst.reunion.estado IS 'ABIERTA_A_COMENTARIOS hasta que se genera el acta.';

CREATE TABLE sst.participante_reunion (
    reunion_id  bigint NOT NULL REFERENCES sst.reunion(id) ON DELETE RESTRICT,
    empleado_id bigint NOT NULL REFERENCES empleados.empleado(id) ON DELETE RESTRICT,
    PRIMARY KEY (reunion_id, empleado_id)
);
COMMENT ON TABLE  sst.participante_reunion IS 'Asociación N—N. Es lo que hace verificable INV-REU-01: solo los participantes registran comentarios (CU-100 FE-01).';
COMMENT ON COLUMN sst.participante_reunion.reunion_id IS 'Reunión.';
COMMENT ON COLUMN sst.participante_reunion.empleado_id IS 'Empleado participante.';

CREATE TABLE sst.comentario_reunion (
    id            bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    reunion_id    bigint        NOT NULL REFERENCES sst.reunion(id) ON DELETE RESTRICT,
    empleado_id   bigint        NOT NULL REFERENCES empleados.empleado(id) ON DELETE RESTRICT,
    texto         varchar(4000) NOT NULL,
    registrado_en timestamptz   NOT NULL DEFAULT now()
);
COMMENT ON TABLE  sst.comentario_reunion IS 'Comentarios de los participantes (RF-SST-20, CU-100). Se conservan tras generarse el acta (INV-REU-02) y no se eliminan (RN-19).';
COMMENT ON COLUMN sst.comentario_reunion.id IS 'Clave primaria técnica.';
COMMENT ON COLUMN sst.comentario_reunion.reunion_id IS 'Reunión comentada.';
COMMENT ON COLUMN sst.comentario_reunion.empleado_id IS 'Autor del comentario.';
COMMENT ON COLUMN sst.comentario_reunion.texto IS 'Texto del comentario.';
COMMENT ON COLUMN sst.comentario_reunion.registrado_en IS 'Instante del registro.';

CREATE TABLE sst.acta_reunion (
    id             bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    reunion_id     bigint      NOT NULL REFERENCES sst.reunion(id) ON DELETE RESTRICT,
    numero_version smallint    NOT NULL DEFAULT 1,
    contenido      text        NOT NULL,
    compromisos    text,
    archivo_ruta   varchar(512),
    generada_en    timestamptz NOT NULL DEFAULT now(),
    generada_por   bigint      REFERENCES seguridad.cuenta_acceso(id) ON DELETE RESTRICT,
    vigente        boolean     NOT NULL DEFAULT true,
    CONSTRAINT uq_acta_version UNIQUE (reunion_id, numero_version),
    CONSTRAINT ck_acta_numero  CHECK (numero_version >= 1)
);
COMMENT ON TABLE  sst.acta_reunion IS 'Acta redactada por el administrador con los comentarios a la vista (CU-101). EL SISTEMA NO LA REDACTA: un acta generada automáticamente a partir de comentarios sueltos no reflejaría lo acordado y carecería de valor como constancia. Una corrección INSERTA una versión nueva (INV-REU-05).';
COMMENT ON COLUMN sst.acta_reunion.id IS 'Clave primaria técnica.';
COMMENT ON COLUMN sst.acta_reunion.reunion_id IS 'Reunión documentada.';
COMMENT ON COLUMN sst.acta_reunion.numero_version IS 'Versión del acta; las anteriores se conservan.';
COMMENT ON COLUMN sst.acta_reunion.contenido IS 'Contenido redactado del acta.';
COMMENT ON COLUMN sst.acta_reunion.compromisos IS 'Compromisos acordados.';
COMMENT ON COLUMN sst.acta_reunion.archivo_ruta IS 'Documento generado, cuando se envía a firma (CU-101 FA-01).';
COMMENT ON COLUMN sst.acta_reunion.generada_en IS 'Instante de generación de esta versión.';
COMMENT ON COLUMN sst.acta_reunion.generada_por IS 'Cuenta administradora que la redactó.';
COMMENT ON COLUMN sst.acta_reunion.vigente IS 'Marca la versión actual del acta.';

CREATE UNIQUE INDEX uq_acta_vigente ON sst.acta_reunion (reunion_id) WHERE vigente;
COMMENT ON INDEX sst.uq_acta_vigente IS 'Una sola versión vigente por reunión.';

CREATE TABLE sst.investigacion_evento (
    id                    bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    tipo                  varchar(25)   NOT NULL,
    empleado_id           bigint        NOT NULL REFERENCES empleados.empleado(id) ON DELETE RESTRICT,
    periodo_laboral_id    bigint        REFERENCES empleados.periodo_laboral(id) ON DELETE RESTRICT,
    cargo_id              bigint        REFERENCES empleados.cargo(id) ON DELETE RESTRICT,
    ocurrido_en           timestamptz   NOT NULL,
    lugar                 varchar(300),
    descripcion           varchar(4000) NOT NULL,
    consecuencias         varchar(2000),
    causas_inmediatas     varchar(4000),
    causas_basicas        varchar(4000),
    conclusiones          text,
    estado                varchar(20)   NOT NULL DEFAULT 'EN_ELABORACION',
    novedad_ausentismo_id bigint        REFERENCES novedades.novedad_ausentismo(id) ON DELETE RESTRICT,
    registrada_en         timestamptz   NOT NULL DEFAULT now(),
    CONSTRAINT ck_investigacion_tipo   CHECK (tipo IN ('INCIDENTE','ACCIDENTE_DE_TRABAJO')),
    CONSTRAINT ck_investigacion_estado CHECK (estado IN ('EN_ELABORACION','COMPLETA','CERRADA'))
);
COMMENT ON TABLE  sst.investigacion_evento IS 'Investigación de incidentes y accidentes de trabajo (RF-SST-07, CU-104). Se conserva de forma indefinida: la investigación de un accidente es exigible durante veinte años. SE ADMITE INVESTIGAR UN EVENTO DE UN EMPLEADO YA RETIRADO (INV-INV-02): el plazo legal puede extenderse más allá del retiro, y por eso no hay restricción que exija empleado activo. El sistema documenta y conserva; NO reporta a la ARL ni al Ministerio del Trabajo.';
COMMENT ON COLUMN sst.investigacion_evento.id IS 'Clave primaria técnica.';
COMMENT ON COLUMN sst.investigacion_evento.tipo IS 'Incidente o accidente de trabajo.';
COMMENT ON COLUMN sst.investigacion_evento.empleado_id IS 'Empleado involucrado.';
COMMENT ON COLUMN sst.investigacion_evento.periodo_laboral_id IS 'Periodo laboral durante el que ocurrió el evento.';
COMMENT ON COLUMN sst.investigacion_evento.cargo_id IS 'Cargo del empleado en el momento del evento, conservado para que el análisis por cargo siga siendo correcto si cambia después.';
COMMENT ON COLUMN sst.investigacion_evento.ocurrido_en IS 'Fecha y hora del evento.';
COMMENT ON COLUMN sst.investigacion_evento.lugar IS 'Lugar donde ocurrió.';
COMMENT ON COLUMN sst.investigacion_evento.descripcion IS 'Descripción del evento.';
COMMENT ON COLUMN sst.investigacion_evento.consecuencias IS 'Consecuencias para el empleado y para la operación.';
COMMENT ON COLUMN sst.investigacion_evento.causas_inmediatas IS 'Causas inmediatas identificadas.';
COMMENT ON COLUMN sst.investigacion_evento.causas_basicas IS 'Causas básicas o raíz identificadas.';
COMMENT ON COLUMN sst.investigacion_evento.conclusiones IS 'Conclusiones de la investigación.';
COMMENT ON COLUMN sst.investigacion_evento.estado IS 'EN_ELABORACION mientras faltan causas o acciones. Una investigación sin causas se admite pero se señala: sin ellas no permite derivar acciones (CU-104 FE-02).';
COMMENT ON COLUMN sst.investigacion_evento.novedad_ausentismo_id IS 'NULO Y OPCIONAL A PROPÓSITO (INV-INV-01): la investigación y la novedad son registros independientes y vinculables. Un incidente sin incapacidad no genera novedad, y una investigación puede iniciarse antes de conocerse los días.';
COMMENT ON COLUMN sst.investigacion_evento.registrada_en IS 'Instante del registro.';

CREATE INDEX ix_investigacion_fecha ON sst.investigacion_evento (ocurrido_en DESC);
COMMENT ON INDEX sst.ix_investigacion_fecha IS 'Listado cronológico de eventos y cálculo de indicadores de accidentalidad.';

CREATE TABLE sst.accion_correctiva (
    id                      bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    investigacion_evento_id bigint        NOT NULL REFERENCES sst.investigacion_evento(id) ON DELETE RESTRICT,
    tipo                    varchar(12)   NOT NULL DEFAULT 'CORRECTIVA',
    descripcion             varchar(2000) NOT NULL,
    responsable             varchar(200),
    fecha_compromiso        date,
    estado                  varchar(15)   NOT NULL DEFAULT 'PENDIENTE',
    fecha_cierre            date,
    CONSTRAINT ck_accion_tipo   CHECK (tipo IN ('CORRECTIVA','PREVENTIVA')),
    CONSTRAINT ck_accion_estado CHECK (estado IN ('PENDIENTE','EN_EJECUCION','CERRADA')),
    CONSTRAINT ck_accion_cierre CHECK ((estado = 'CERRADA') = (fecha_cierre IS NOT NULL))
);
COMMENT ON TABLE  sst.accion_correctiva IS 'Acciones correctivas y preventivas derivadas de una investigación, con responsable y fecha, y seguimiento hasta su cierre (CU-104 paso 4 y FA-03).';
COMMENT ON COLUMN sst.accion_correctiva.id IS 'Clave primaria técnica.';
COMMENT ON COLUMN sst.accion_correctiva.investigacion_evento_id IS 'Investigación que originó la acción.';
COMMENT ON COLUMN sst.accion_correctiva.tipo IS 'Correctiva o preventiva.';
COMMENT ON COLUMN sst.accion_correctiva.descripcion IS 'Descripción de la acción comprometida.';
COMMENT ON COLUMN sst.accion_correctiva.responsable IS 'Responsable de ejecutarla.';
COMMENT ON COLUMN sst.accion_correctiva.fecha_compromiso IS 'Fecha comprometida para su ejecución.';
COMMENT ON COLUMN sst.accion_correctiva.estado IS 'Estado de seguimiento hasta el cierre.';
COMMENT ON COLUMN sst.accion_correctiva.fecha_cierre IS 'Fecha de cierre efectivo, ligada al estado por CHECK.';

CREATE TABLE sst.evidencia_investigacion (
    id                      bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    investigacion_evento_id bigint       NOT NULL REFERENCES sst.investigacion_evento(id) ON DELETE RESTRICT,
    archivo_ruta            varchar(512) NOT NULL,
    archivo_nombre_original varchar(255) NOT NULL,
    archivo_formato         varchar(6)   NOT NULL,
    archivo_tamano_bytes    bigint       NOT NULL,
    archivo_hash            char(64)     NOT NULL,
    descripcion             varchar(500),
    cargada_en              timestamptz  NOT NULL DEFAULT now(),
    CONSTRAINT ck_evidencia_investigacion_formato CHECK (archivo_formato IN ('PDF','JPG','PNG','DOCX'))
);
COMMENT ON TABLE  sst.evidencia_investigacion IS 'Evidencias de la investigación: fotografías, declaraciones e informes de la ARL (CU-104 paso 5).';
COMMENT ON COLUMN sst.evidencia_investigacion.id IS 'Clave primaria técnica.';
COMMENT ON COLUMN sst.evidencia_investigacion.investigacion_evento_id IS 'Investigación documentada.';
COMMENT ON COLUMN sst.evidencia_investigacion.archivo_ruta IS 'Clave del objeto en el almacenamiento (criterio C9).';
COMMENT ON COLUMN sst.evidencia_investigacion.archivo_nombre_original IS 'Nombre original de la evidencia.';
COMMENT ON COLUMN sst.evidencia_investigacion.archivo_formato IS 'Formato de la evidencia.';
COMMENT ON COLUMN sst.evidencia_investigacion.archivo_tamano_bytes IS 'Tamaño en bytes.';
COMMENT ON COLUMN sst.evidencia_investigacion.archivo_hash IS 'Huella SHA-256.';
COMMENT ON COLUMN sst.evidencia_investigacion.descripcion IS 'Descripción de la evidencia.';
COMMENT ON COLUMN sst.evidencia_investigacion.cargada_en IS 'Instante de la carga.';

CREATE TABLE sst.cambio_sgsst (
    id                bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    descripcion       varchar(2000) NOT NULL,
    motivo            varchar(2000) NOT NULL,
    fecha             date          NOT NULL,
    responsable       varchar(200)  NOT NULL,
    impacto           varchar(2000),
    estado_elemento_id bigint       NOT NULL REFERENCES empleados.elemento_catalogo(id) ON DELETE RESTRICT,
    registrado_en     timestamptz   NOT NULL DEFAULT now()
);
COMMENT ON TABLE  sst.cambio_sgsst IS 'Matriz de cambios del SG-SST con los siete campos del Anexo G (RF-SST-04). ENTIDAD PROPIA Y NO MATRIZ (DEC-040): no figura entre las siete matrices de §6.15 y lleva historial de seguimiento y evidencias adjuntas que una fila de grilla no soporta. La gestión del cambio es obligación expresa del Decreto 1072 de 2015.';
COMMENT ON COLUMN sst.cambio_sgsst.id IS 'Clave primaria técnica.';
COMMENT ON COLUMN sst.cambio_sgsst.descripcion IS 'Descripción del cambio (Anexo G).';
COMMENT ON COLUMN sst.cambio_sgsst.motivo IS 'Motivo o justificación (Anexo G).';
COMMENT ON COLUMN sst.cambio_sgsst.fecha IS 'Fecha del cambio (Anexo G).';
COMMENT ON COLUMN sst.cambio_sgsst.responsable IS 'Responsable del cambio (Anexo G).';
COMMENT ON COLUMN sst.cambio_sgsst.impacto IS 'Impacto generado. Un cambio sin impacto valorado se admite pero se señala: no cumple la finalidad de la gestión del cambio (CU-087 FE-01).';
COMMENT ON COLUMN sst.cambio_sgsst.estado_elemento_id IS 'Estado del cambio, resuelto contra el catálogo paramétrico ESTADO_CAMBIO_SGSST (DEC-040): el Anexo G exige el campo sin enumerar sus valores, y el área de SST los define en la puesta en marcha.';
COMMENT ON COLUMN sst.cambio_sgsst.registrado_en IS 'Instante del registro.';

CREATE TABLE sst.seguimiento_cambio (
    id                 bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    cambio_sgsst_id    bigint        NOT NULL REFERENCES sst.cambio_sgsst(id) ON DELETE RESTRICT,
    estado_elemento_id bigint        NOT NULL REFERENCES empleados.elemento_catalogo(id) ON DELETE RESTRICT,
    observacion        varchar(2000),
    registrado_en      timestamptz   NOT NULL DEFAULT now(),
    registrado_por     bigint        REFERENCES seguridad.cuenta_acceso(id) ON DELETE RESTRICT
);
COMMENT ON TABLE  sst.seguimiento_cambio IS 'Historial de seguimiento de un cambio conforme avanza su implementación, conservando cada actualización (CU-087 FA-01).';
COMMENT ON COLUMN sst.seguimiento_cambio.id IS 'Clave primaria técnica.';
COMMENT ON COLUMN sst.seguimiento_cambio.cambio_sgsst_id IS 'Cambio al que pertenece el seguimiento.';
COMMENT ON COLUMN sst.seguimiento_cambio.estado_elemento_id IS 'Estado alcanzado en este seguimiento.';
COMMENT ON COLUMN sst.seguimiento_cambio.observacion IS 'Observación del seguimiento.';
COMMENT ON COLUMN sst.seguimiento_cambio.registrado_en IS 'Instante del seguimiento.';
COMMENT ON COLUMN sst.seguimiento_cambio.registrado_por IS 'Cuenta administradora que lo registró.';

CREATE TABLE sst.evidencia_cambio (
    id                      bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    cambio_sgsst_id         bigint       NOT NULL REFERENCES sst.cambio_sgsst(id) ON DELETE RESTRICT,
    archivo_ruta            varchar(512) NOT NULL,
    archivo_nombre_original varchar(255) NOT NULL,
    archivo_formato         varchar(6)   NOT NULL,
    archivo_tamano_bytes    bigint       NOT NULL,
    archivo_hash            char(64)     NOT NULL,
    cargada_en              timestamptz  NOT NULL DEFAULT now(),
    CONSTRAINT ck_evidencia_cambio_formato CHECK (archivo_formato IN ('PDF','JPG','PNG','DOCX','XLSX'))
);
COMMENT ON TABLE  sst.evidencia_cambio IS 'Evidencias o documentos adjuntos del cambio, séptimo campo del Anexo G.';
COMMENT ON COLUMN sst.evidencia_cambio.id IS 'Clave primaria técnica.';
COMMENT ON COLUMN sst.evidencia_cambio.cambio_sgsst_id IS 'Cambio documentado.';
COMMENT ON COLUMN sst.evidencia_cambio.archivo_ruta IS 'Clave del objeto en el almacenamiento (criterio C9).';
COMMENT ON COLUMN sst.evidencia_cambio.archivo_nombre_original IS 'Nombre original de la evidencia.';
COMMENT ON COLUMN sst.evidencia_cambio.archivo_formato IS 'Formato de la evidencia.';
COMMENT ON COLUMN sst.evidencia_cambio.archivo_tamano_bytes IS 'Tamaño en bytes.';
COMMENT ON COLUMN sst.evidencia_cambio.archivo_hash IS 'Huella SHA-256.';
COMMENT ON COLUMN sst.evidencia_cambio.cargada_en IS 'Instante de la carga.';

CREATE TABLE sst.indicador_sgsst (
    id                  bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    nombre              varchar(200)  NOT NULL,
    tipo                varchar(12)   NOT NULL,
    meta                numeric(10,2),
    formula_descriptiva varchar(1000),
    origen              varchar(10)   NOT NULL DEFAULT 'MANUAL',
    estado              varchar(15)   NOT NULL DEFAULT 'ACTIVO',
    CONSTRAINT ck_indicador_tipo   CHECK (tipo IN ('EFICIENCIA','EFICACIA','EFECTIVIDAD')),
    CONSTRAINT ck_indicador_origen CHECK (origen IN ('CALCULADO','MANUAL')),
    CONSTRAINT ck_indicador_estado CHECK (estado IN ('ACTIVO','DESACTIVADO'))
);
COMMENT ON TABLE  sst.indicador_sgsst IS 'Indicadores del SG-SST con su meta y su tipo (RF-SST-06, CU-103). El artículo 30 de la Resolución 0312 de 2019 exige llevar un registro anual de indicadores mínimos, entre ellos el de AUSENTISMO POR CAUSA MÉDICA, que el sistema alimenta directamente desde las novedades registradas.';
COMMENT ON COLUMN sst.indicador_sgsst.id IS 'Clave primaria técnica.';
COMMENT ON COLUMN sst.indicador_sgsst.nombre IS 'Nombre del indicador.';
COMMENT ON COLUMN sst.indicador_sgsst.tipo IS 'Eficiencia, eficacia o efectividad (Anexo F).';
COMMENT ON COLUMN sst.indicador_sgsst.meta IS 'Meta del indicador. Sin meta el sistema registra la medición pero no muestra cumplimiento: no hay contra qué comparar (CU-103 FE-01).';
COMMENT ON COLUMN sst.indicador_sgsst.formula_descriptiva IS 'Fórmula en texto, tal como se documenta ante una inspección.';
COMMENT ON COLUMN sst.indicador_sgsst.origen IS 'CALCULADO marca los que el sistema alimenta solo: ausentismo por causa médica, porcentaje de ejecución del plan y avance de gestión del riesgo (INV-IND-S-01).';
COMMENT ON COLUMN sst.indicador_sgsst.estado IS 'Permite retirar un indicador sin borrar sus mediciones históricas.';

CREATE TABLE sst.medicion_indicador (
    id                bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    indicador_sgsst_id bigint        NOT NULL REFERENCES sst.indicador_sgsst(id) ON DELETE RESTRICT,
    periodo_anio      smallint       NOT NULL,
    periodo_mes       smallint       NOT NULL,
    valor             numeric(14,4)  NOT NULL,
    observacion       varchar(1000),
    registrada_en     timestamptz    NOT NULL DEFAULT now(),
    CONSTRAINT uq_medicion UNIQUE (indicador_sgsst_id, periodo_anio, periodo_mes),
    CONSTRAINT ck_medicion_mes  CHECK (periodo_mes BETWEEN 1 AND 12),
    CONSTRAINT ck_medicion_anio CHECK (periodo_anio BETWEEN 2000 AND 2200)
);
COMMENT ON TABLE  sst.medicion_indicador IS 'Medición periódica de un indicador. LAS MEDICIONES HISTÓRICAS NO SE MODIFICAN NI SE ELIMINAN (INV-IND-S-03): como en el registro de auditoría y en las evidencias de firma, se revocan UPDATE y DELETE al rol de aplicación.';
COMMENT ON COLUMN sst.medicion_indicador.id IS 'Clave primaria técnica.';
COMMENT ON COLUMN sst.medicion_indicador.indicador_sgsst_id IS 'Indicador medido.';
COMMENT ON COLUMN sst.medicion_indicador.periodo_anio IS 'Año del periodo medido.';
COMMENT ON COLUMN sst.medicion_indicador.periodo_mes IS 'Mes del periodo medido.';
COMMENT ON COLUMN sst.medicion_indicador.valor IS 'Valor obtenido en el periodo.';
COMMENT ON COLUMN sst.medicion_indicador.observacion IS 'Observación cualitativa de la medición.';
COMMENT ON COLUMN sst.medicion_indicador.registrada_en IS 'Instante del registro.';

CREATE TABLE sst.sancion_comunicado (
    id                      bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    tipo                    varchar(12)   NOT NULL,
    asunto                  varchar(300)  NOT NULL,
    fecha                   date          NOT NULL,
    motivo                  varchar(1000),
    descripcion             text,
    archivo_ruta            varchar(512),
    archivo_nombre_original varchar(255),
    archivo_formato         varchar(6),
    archivo_tamano_bytes    bigint,
    archivo_hash            char(64),
    registrado_en           timestamptz   NOT NULL DEFAULT now(),
    CONSTRAINT ck_sancion_tipo    CHECK (tipo IN ('SANCION','COMUNICADO')),
    CONSTRAINT ck_sancion_formato CHECK (archivo_formato IS NULL OR archivo_formato IN ('PDF','DOCX'))
);
COMMENT ON TABLE  sst.sancion_comunicado IS 'Sanciones y comunicados internos de SST (RF-SST-08, CU-105). El sistema DOCUMENTA sanciones ya decididas conforme al reglamento interno; no determina su procedencia, no aplica escalas disciplinarias y no sustituye el procedimiento de descargos. Al no existir control de jornada, NINGUNA sanción puede derivarse de los registros de asistencia (RN-17).';
COMMENT ON COLUMN sst.sancion_comunicado.id IS 'Clave primaria técnica.';
COMMENT ON COLUMN sst.sancion_comunicado.tipo IS 'Sanción o comunicado.';
COMMENT ON COLUMN sst.sancion_comunicado.asunto IS 'Asunto del documento.';
COMMENT ON COLUMN sst.sancion_comunicado.fecha IS 'Fecha del documento.';
COMMENT ON COLUMN sst.sancion_comunicado.motivo IS 'Motivo de la sanción o del comunicado.';
COMMENT ON COLUMN sst.sancion_comunicado.descripcion IS 'Descripción detallada.';
COMMENT ON COLUMN sst.sancion_comunicado.archivo_ruta IS 'Documento asociado, que puede enviarse a firma para dejar constancia de recibido (CU-105 FA-01).';
COMMENT ON COLUMN sst.sancion_comunicado.archivo_nombre_original IS 'Nombre original del documento.';
COMMENT ON COLUMN sst.sancion_comunicado.archivo_formato IS 'Formato del documento.';
COMMENT ON COLUMN sst.sancion_comunicado.archivo_tamano_bytes IS 'Tamaño en bytes.';
COMMENT ON COLUMN sst.sancion_comunicado.archivo_hash IS 'Huella SHA-256.';
COMMENT ON COLUMN sst.sancion_comunicado.registrado_en IS 'Instante del registro.';

CREATE TABLE sst.destinatario_sancion (
    id                     bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    sancion_comunicado_id  bigint      NOT NULL REFERENCES sst.sancion_comunicado(id) ON DELETE RESTRICT,
    empleado_id            bigint      NOT NULL REFERENCES empleados.empleado(id) ON DELETE RESTRICT,
    periodo_laboral_id     bigint      NOT NULL REFERENCES empleados.periodo_laboral(id) ON DELETE RESTRICT,
    enviado_en             timestamptz,
    entrega_por_otro_medio boolean     NOT NULL DEFAULT false,
    CONSTRAINT uq_destinatario_sancion UNIQUE (sancion_comunicado_id, empleado_id)
);
COMMENT ON TABLE  sst.destinatario_sancion IS 'Destinatarios de la sanción o comunicado. Las sanciones se conservan en el histórico del empleado y no se eliminan (RN-19).';
COMMENT ON COLUMN sst.destinatario_sancion.id IS 'Clave primaria técnica.';
COMMENT ON COLUMN sst.destinatario_sancion.sancion_comunicado_id IS 'Sanción o comunicado.';
COMMENT ON COLUMN sst.destinatario_sancion.empleado_id IS 'Empleado destinatario.';
COMMENT ON COLUMN sst.destinatario_sancion.periodo_laboral_id IS 'Periodo laboral al que pertenece (criterio C7).';
COMMENT ON COLUMN sst.destinatario_sancion.enviado_en IS 'Instante del envío al correo registrado.';
COMMENT ON COLUMN sst.destinatario_sancion.entrega_por_otro_medio IS 'Verdadero cuando el empleado no tiene correo y debe entregarse por otro medio (CU-105 FE-01).';

CREATE TABLE sst.formato_actividades_sst (
    id                       bigint GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    anio                     smallint      NOT NULL,
    numero_version           smallint      NOT NULL DEFAULT 1,
    codigo_matriz_documental varchar(60)   NOT NULL,
    fecha                    date          NOT NULL,
    alcance                  text          NOT NULL,
    objetivo                 text          NOT NULL,
    meta                     text          NOT NULL,
    tipo_indicador           varchar(12)   NOT NULL,
    criterio_aceptacion      varchar(200)  NOT NULL,
    razon_social             varchar(200)  NOT NULL,
    representante_sst        varchar(200)  NOT NULL,
    representante_legal      varchar(200)  NOT NULL,
    cumplimiento_propuesto   numeric(5,2),
    cumplimiento_real        numeric(5,2),
    archivo_ruta             varchar(512),
    generado_en              timestamptz   NOT NULL DEFAULT now(),
    generado_por             bigint        REFERENCES seguridad.cuenta_acceso(id) ON DELETE RESTRICT,
    CONSTRAINT uq_formato_actividades UNIQUE (anio, numero_version),
    CONSTRAINT ck_formato_numero    CHECK (numero_version >= 1),
    CONSTRAINT ck_formato_indicador CHECK (tipo_indicador IN ('EFICIENCIA','EFICACIA','EFECTIVIDAD')),
    CONSTRAINT ck_formato_cumplimiento CHECK (
        (cumplimiento_propuesto IS NULL OR cumplimiento_propuesto BETWEEN 0 AND 100) AND
        (cumplimiento_real      IS NULL OR cumplimiento_real      BETWEEN 0 AND 100))
);
COMMENT ON TABLE  sst.formato_actividades_sst IS 'Documento controlado de Actividades SST con la estructura del Anexo F (RF-SST-23, CU-106). CADA REGENERACIÓN INSERTA UNA FILA con versión incrementada (INV-FMT-03): sobrescribirla convertiría un documento controlado en uno ordinario y anularía el propósito del control documental, cuyo valor reside en poder acreditar cuál estaba vigente en cada momento.';
COMMENT ON COLUMN sst.formato_actividades_sst.id IS 'Clave primaria técnica.';
COMMENT ON COLUMN sst.formato_actividades_sst.anio IS 'Año del plan que documenta.';
COMMENT ON COLUMN sst.formato_actividades_sst.numero_version IS 'Versión del documento controlado.';
COMMENT ON COLUMN sst.formato_actividades_sst.codigo_matriz_documental IS 'Código de la matriz documental del encabezado (Anexo F).';
COMMENT ON COLUMN sst.formato_actividades_sst.fecha IS 'Fecha del documento (Anexo F, encabezado).';
COMMENT ON COLUMN sst.formato_actividades_sst.alcance IS 'Alcance declarado del plan.';
COMMENT ON COLUMN sst.formato_actividades_sst.objetivo IS 'Objetivo del plan.';
COMMENT ON COLUMN sst.formato_actividades_sst.meta IS 'Meta del plan.';
COMMENT ON COLUMN sst.formato_actividades_sst.tipo_indicador IS 'Tipo de indicador del Anexo F.';
COMMENT ON COLUMN sst.formato_actividades_sst.criterio_aceptacion IS 'Criterio de aceptación declarado, por ejemplo AC menor que 90%.';
COMMENT ON COLUMN sst.formato_actividades_sst.razon_social IS 'Razón social de la empresa.';
COMMENT ON COLUMN sst.formato_actividades_sst.representante_sst IS 'Representante de SST.';
COMMENT ON COLUMN sst.formato_actividades_sst.representante_legal IS 'Representante legal.';
COMMENT ON COLUMN sst.formato_actividades_sst.cumplimiento_propuesto IS 'Cumplimiento propuesto que figura al pie (Anexo F).';
COMMENT ON COLUMN sst.formato_actividades_sst.cumplimiento_real IS 'Cumplimiento real, calculado desde el porcentaje de ejecución del plan (CU-083) sin digitación.';
COMMENT ON COLUMN sst.formato_actividades_sst.archivo_ruta IS 'Documento generado (criterio C9).';
COMMENT ON COLUMN sst.formato_actividades_sst.generado_en IS 'Instante de generación de esta versión.';
COMMENT ON COLUMN sst.formato_actividades_sst.generado_por IS 'Cuenta administradora que lo generó.';
-- ============================================================================
-- Vistas de lo derivable (MER §21.1, criterio C11)
-- El esquema reportes NO contiene tablas: los reportes se generan bajo demanda.
-- ============================================================================

CREATE VIEW reportes.v_ficha_empleado AS
SELECT e.id AS empleado_id, e.identidad_numero, e.nombres, e.apellidos, e.estado,
       c.id AS cargo_id, c.nombre AS cargo, c.area_dependencia,
       date_part('year', age(e.fecha_nacimiento))::smallint AS edad,
       pl.id AS periodo_laboral_id, pl.fecha_inicio AS fecha_ingreso,
       ct.tipo AS tipo_contrato_vigente
FROM empleados.empleado e
JOIN empleados.cargo c ON c.id = e.cargo_id
LEFT JOIN empleados.periodo_laboral pl ON pl.empleado_id = e.id AND pl.estado = 'VIGENTE'
LEFT JOIN contratos.contrato ct ON ct.periodo_laboral_id = pl.id AND ct.estado = 'VIGENTE';
COMMENT ON VIEW reportes.v_ficha_empleado IS 'Los cuatro datos derivados de la ficha resueltos en un solo lugar: área desde el cargo, fecha de ingreso desde el periodo vigente, tipo de contrato desde el contrato vigente y edad desde la fecha de nacimiento (criterio C11, RN-21, RF-EMP-08). Ninguno tiene columna. El tipo de contrato puede venir nulo: un empleado activo puede no tener contrato vigente (CU-038 FA-02).';

CREATE VIEW reportes.v_vencimiento AS
SELECT 'DOCUMENTO'::varchar(25) AS entidad_tipo, d.id AS entidad_id, d.empleado_id,
       d.nombre AS descripcion, d.fecha_vencimiento,
       (d.fecha_vencimiento - CURRENT_DATE) AS dias_restantes,
       (d.fecha_vencimiento < CURRENT_DATE) AS vencido
FROM documental.documento_empleado d
JOIN empleados.empleado e ON e.id = d.empleado_id AND e.estado = 'ACTIVO'
WHERE d.tiene_vencimiento AND d.estado = 'VIGENTE'
UNION ALL
SELECT 'CONTRATO', ct.id, ct.empleado_id, ct.tipo, ct.fecha_terminacion,
       (ct.fecha_terminacion - CURRENT_DATE), (ct.fecha_terminacion < CURRENT_DATE)
FROM contratos.contrato ct
JOIN empleados.empleado e ON e.id = ct.empleado_id AND e.estado = 'ACTIVO'
WHERE ct.estado = 'VIGENTE' AND ct.tiene_vencimiento
UNION ALL
SELECT 'EVALUACION_MEDICA', em.id, em.empleado_id, em.tipo, em.proxima_evaluacion_fecha,
       (em.proxima_evaluacion_fecha - CURRENT_DATE), (em.proxima_evaluacion_fecha < CURRENT_DATE)
FROM sst.evaluacion_medica em
JOIN empleados.empleado e ON e.id = em.empleado_id AND e.estado = 'ACTIVO'
WHERE em.proxima_evaluacion_fecha IS NOT NULL;
COMMENT ON VIEW reportes.v_vencimiento IS 'Reporte consolidado de vencimientos (RF-REP-02, CU-115). La condición de vencido se calcula aquí y no se almacena (DEC-031). Solo empleados activos: los vencimientos de un retirado no requieren gestión (RN-04, RN-11).';

CREATE VIEW reportes.v_calendario_empleado AS
SELECT n.empleado_id, d::date AS fecha, 'NOVEDAD'::varchar(12) AS clase,
       n.tipo::varchar(40) AS detalle, n.id AS origen_id
FROM novedades.novedad_ausentismo n
CROSS JOIN LATERAL generate_series(n.fecha_inicio, n.fecha_fin, interval '1 day') AS d
WHERE n.estado = 'APROBADA'
UNION ALL
SELECT m.empleado_id, m.fecha_local, 'MARCACION', m.origen::varchar(40), m.id
FROM asistencia.marcacion m;
COMMENT ON VIEW reportes.v_calendario_empleado IS 'Calendario descriptivo por día (RF-TIE-01, CU-051). PROYECCIÓN, no entidad (DEC-033): almacenarlo crearía dos fuentes de verdad que divergirían al cancelarse una novedad. Es descriptivo: no compara contra ninguna meta ni determina cumplimiento (RN-17).';

CREATE VIEW reportes.v_horas_trabajadas_dia AS
WITH par AS (
    SELECT m.empleado_id, m.fecha_local, m.ocurrida_en AS entrada, m.tipo,
           LEAD(m.ocurrida_en) OVER (PARTITION BY m.empleado_id, m.fecha_local ORDER BY m.ocurrida_en) AS salida,
           LEAD(m.tipo)        OVER (PARTITION BY m.empleado_id, m.fecha_local ORDER BY m.ocurrida_en) AS tipo_siguiente
    FROM asistencia.marcacion m)
SELECT empleado_id, fecha_local,
       (SUM(EXTRACT(EPOCH FROM (salida - entrada)) / 3600.0)
          FILTER (WHERE tipo = 'ENTRADA' AND tipo_siguiente = 'SALIDA'))::numeric(6,2) AS horas_trabajadas,
       bool_or(tipo = 'ENTRADA' AND (salida IS NULL OR tipo_siguiente <> 'SALIDA')) AS registro_incompleto
FROM par GROUP BY empleado_id, fecha_local;
COMMENT ON VIEW reportes.v_horas_trabajadas_dia IS 'Horas entre marcaciones emparejadas (RF-ASI-02, CU-059). Aritmética sobre el propio registro: no se compara contra jornada alguna ni genera alerta (RN-17, RN-18). Un día con entrada sin salida se señala como incompleto: el sistema NUNCA infiere una marcación faltante, porque suponerla produciría un dato inventado indistinguible de uno real (CU-059 FE-01).';

CREATE VIEW reportes.v_consolidado_mensual AS
SELECT e.id AS empleado_id, date_trunc('month', c.fecha)::date AS mes,
       COUNT(DISTINCT c.fecha) FILTER (WHERE c.clase = 'MARCACION') AS dias_con_marcacion,
       COUNT(DISTINCT c.fecha) FILTER (WHERE c.clase = 'NOVEDAD')   AS dias_cubiertos_por_novedades
FROM empleados.empleado e
LEFT JOIN reportes.v_calendario_empleado c ON c.empleado_id = e.id
WHERE e.estado = 'ACTIVO'
GROUP BY e.id, date_trunc('month', c.fecha);
COMMENT ON VIEW reportes.v_consolidado_mensual IS 'Consolidado general con las tres columnas de RF-TIE-03 y ninguna más (CU-053). NO incluye meta del mes ni saldo final: esos conceptos fueron retirados del alcance (RN-17, DEC-010) y una vista no puede almacenarlos por descuido.';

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

-- ============================================================================
-- PRIVILEGIOS
-- ============================================================================
DO $roles$
BEGIN
  IF NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname='recuca_app')       THEN CREATE ROLE recuca_app       NOLOGIN; END IF;
  IF NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname='recuca_migracion') THEN CREATE ROLE recuca_migracion NOLOGIN; END IF;
  IF NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname='recuca_lectura')   THEN CREATE ROLE recuca_lectura   NOLOGIN; END IF;
END $roles$;

DO $priv$
DECLARE s text;
BEGIN
  FOREACH s IN ARRAY ARRAY['compartido','seguridad','empleados','documental','contratos','novedades',
                           'asistencia','seguridad_social','notificaciones','biblioteca','matrices',
                           'firma','capacitaciones','sst','reportes']
  LOOP
    EXECUTE format('GRANT USAGE ON SCHEMA %I TO recuca_app, recuca_lectura, recuca_migracion', s);
    -- Solo el rol de migración crea objetos. recuca_app y recuca_lectura no
    -- reciben CREATE en ningún esquema: la aplicación no altera su propia
    -- estructura en caliente (OWASP A05, separación de privilegios). Flyway se
    -- conecta con recuca_migracion y es el único que aplica DDL.
    EXECUTE format('GRANT CREATE ON SCHEMA %I TO recuca_migracion', s);
    EXECUTE format('GRANT SELECT, INSERT, UPDATE ON ALL TABLES IN SCHEMA %I TO recuca_app', s);
    EXECUTE format('GRANT SELECT ON ALL TABLES IN SCHEMA %I TO recuca_lectura', s);
    EXECUTE format('GRANT ALL ON ALL TABLES IN SCHEMA %I TO recuca_migracion', s);
    EXECUTE format('ALTER DEFAULT PRIVILEGES IN SCHEMA %I GRANT SELECT, INSERT, UPDATE ON TABLES TO recuca_app', s);
    EXECUTE format('ALTER DEFAULT PRIVILEGES IN SCHEMA %I GRANT SELECT ON TABLES TO recuca_lectura', s);
  END LOOP;
END $priv$;

-- RN-19 y criterio C6: el rol de aplicación NO recibe DELETE en ningún esquema
-- de negocio. Las dos excepciones documentadas del MER, más la de sesiones, son
-- las únicas que lo requieren y se conceden de forma nominal.
GRANT DELETE ON seguridad.contrasena_anterior            TO recuca_app;
GRANT DELETE ON compartido.aviso_vencimiento_emitido     TO recuca_app;
GRANT DELETE ON seguridad.sesion                         TO recuca_app;

-- RN-07, INV-AUD-01: la bitácora es de solo inserción.
-- OJO: registro_auditoria está particionada. Revocar solo sobre la tabla padre
-- deja el hueco abierto, porque una sentencia dirigida directamente a la
-- partición (UPDATE compartido.registro_auditoria_2026 ...) se valida contra el
-- ACL de la partición, no contra el del padre. Se revoca sobre el padre y sobre
-- todas las particiones existentes.
REVOKE UPDATE ON compartido.registro_auditoria FROM recuca_app;
DO $rev_aud$
DECLARE p regclass;
BEGIN
  FOR p IN SELECT i.inhrelid::regclass FROM pg_inherits i
           WHERE i.inhparent = 'compartido.registro_auditoria'::regclass
  LOOP
    EXECUTE format('REVOKE UPDATE, DELETE, TRUNCATE ON %s FROM recuca_app', p);
  END LOOP;
END $rev_aud$;

-- Y para las particiones FUTURAS: ALTER DEFAULT PRIVILEGES concedería UPDATE a
-- recuca_app sobre cualquier tabla nueva del esquema compartido, incluida una
-- partición creada el año que viene. Esta función es el único camino admitido
-- para crear particiones de la bitácora: crea el rango y deja los privilegios
-- correctos en el mismo acto, de modo que el invariante no dependa de que quien
-- opere la base recuerde revocar.
CREATE FUNCTION compartido.crear_particion_auditoria(p_anio integer)
RETURNS text
LANGUAGE plpgsql
AS $crear$
DECLARE v_nombre text := format('registro_auditoria_%s', p_anio);
BEGIN
  -- Nota operativa: la bitácora tiene partición DEFAULT (registro_auditoria_futuro).
  -- Si esa partición ya contiene filas del año que se va a crear, PostgreSQL
  -- rechaza el CREATE ... PARTITION OF. Por eso la partición del año siguiente
  -- se crea ANTES de que empiece, no después. La tarea programada que la crea
  -- debe ejecutarse en el último trimestre del año en curso.
  IF p_anio < 2026 OR p_anio > 2200 THEN
    RAISE EXCEPTION 'Año fuera de rango razonable: %', p_anio;
  END IF;
  IF EXISTS (SELECT 1 FROM pg_class c JOIN pg_namespace n ON n.oid=c.relnamespace
             WHERE n.nspname='compartido' AND c.relname=v_nombre) THEN
    RETURN format('La partición %s ya existía; no se hizo nada.', v_nombre);
  END IF;
  EXECUTE format(
    'CREATE TABLE compartido.%I PARTITION OF compartido.registro_auditoria
       FOR VALUES FROM (%L) TO (%L)',
    v_nombre, format('%s-01-01 00:00:00+00', p_anio), format('%s-01-01 00:00:00+00', p_anio + 1));
  EXECUTE format('REVOKE ALL ON compartido.%I FROM recuca_app', v_nombre);
  EXECUTE format('GRANT SELECT, INSERT ON compartido.%I TO recuca_app', v_nombre);
  EXECUTE format('GRANT SELECT ON compartido.%I TO recuca_lectura', v_nombre);
  EXECUTE format('GRANT ALL ON compartido.%I TO recuca_migracion', v_nombre);
  RETURN format('Partición %s creada con privilegios de solo inserción.', v_nombre);
END $crear$;
COMMENT ON FUNCTION compartido.crear_particion_auditoria(integer) IS
'Crea la partición anual de la bitácora y aplica en el mismo acto los privilegios de solo inserción (RN-07, INV-AUD-01). Es el único camino admitido para crear particiones: hacerlo con un CREATE TABLE suelto haría que ALTER DEFAULT PRIVILEGES concediera UPDATE a recuca_app sobre la partición nueva y el invariante de bitácora inmutable quedaría roto sin que nadie lo notara.';
REVOKE EXECUTE ON FUNCTION compartido.crear_particion_auditoria(integer) FROM PUBLIC;
GRANT  EXECUTE ON FUNCTION compartido.crear_particion_auditoria(integer) TO recuca_migracion;
-- RF-FIR-02, INV-FIR-11: la evidencia de firma no se modifica jamás.
REVOKE UPDATE ON firma.firmante FROM recuca_app;
GRANT  UPDATE (estado, notificado_en, evidencia_identidad, evidencia_fecha_hora,
               evidencia_datos_proveedor, evidencia_huella_documento, motivo_rechazo)
       ON firma.firmante TO recuca_app;
-- INV-IND-S-03: las mediciones históricas no se modifican.
REVOKE UPDATE ON sst.medicion_indicador FROM recuca_app;
-- El historial no destructivo no admite modificación una vez escrito, salvo la
-- bandera que desmarca la versión anterior.
REVOKE UPDATE ON documental.version_documento  FROM recuca_app;
REVOKE UPDATE ON biblioteca.version_archivo    FROM recuca_app;
REVOKE UPDATE ON contratos.documento_contrato  FROM recuca_app;
GRANT  UPDATE (vigente) ON documental.version_documento TO recuca_app;
GRANT  UPDATE (vigente) ON biblioteca.version_archivo   TO recuca_app;
GRANT  UPDATE (vigente) ON contratos.documento_contrato TO recuca_app;

-- ============================================================================
-- PROPIEDAD DE LOS OBJETOS
-- ----------------------------------------------------------------------------
-- Modelo de despliegue: recuca_migracion es el DUEÑO de todo el esquema y la
-- única identidad que aplica DDL (Flyway se conecta con ella). recuca_app solo
-- tiene DML acotado y recuca_lectura solo SELECT. Esta separación es la que
-- sostiene RN-19 y OWASP A05: aunque la aplicación quedara comprometida, no
-- puede alterar su propia estructura, quitarse una restricción ni borrar la
-- bitácora, porque no es dueña de nada.
--
-- El bloque se ejecuta al final y de forma idempotente para que la propiedad
-- sea la correcta INDEPENDIENTEMENTE de con qué identidad se cargue el script:
-- si se carga como superusuario (caso típico en local o en la primera puesta en
-- marcha), sin esto los objetos quedarían del superusuario y operaciones que
-- exigen ser dueño —como adjuntar una partición nueva a la bitácora— fallarían
-- después en producción con un error difícil de diagnosticar.
DO $owner2$
DECLARE
  v_esquemas text[] := ARRAY['compartido','seguridad','empleados','documental','contratos',
                             'novedades','asistencia','seguridad_social','notificaciones',
                             'biblioteca','matrices','firma','capacitaciones','sst','reportes'];
  s text; r record;
BEGIN
  FOREACH s IN ARRAY v_esquemas LOOP
    EXECUTE format('ALTER SCHEMA %I OWNER TO recuca_migracion', s);
  END LOOP;

  FOR r IN SELECT n.nspname, c.relname, c.relkind
           FROM pg_class c JOIN pg_namespace n ON n.oid = c.relnamespace
           WHERE n.nspname = ANY (v_esquemas) AND c.relkind IN ('r','p','v','S')
           ORDER BY CASE c.relkind WHEN 'p' THEN 1 WHEN 'r' THEN 2 ELSE 3 END
  LOOP
    IF r.relkind = 'v' THEN
      EXECUTE format('ALTER VIEW %I.%I OWNER TO recuca_migracion', r.nspname, r.relname);
    ELSIF r.relkind = 'S' THEN
      -- Las secuencias de columnas IDENTITY siguen a su tabla y no admiten
      -- ALTER SEQUENCE OWNER TO por separado; se omiten a propósito.
      CONTINUE;
    ELSE
      EXECUTE format('ALTER TABLE %I.%I OWNER TO recuca_migracion', r.nspname, r.relname);
    END IF;
  END LOOP;

  FOR r IN SELECT n.nspname, p.oid::regprocedure AS firma
           FROM pg_proc p JOIN pg_namespace n ON n.oid = p.pronamespace
           WHERE n.nspname = ANY (v_esquemas)
  LOOP
    EXECUTE format('ALTER FUNCTION %s OWNER TO recuca_migracion', r.firma);
  END LOOP;
END $owner2$;
