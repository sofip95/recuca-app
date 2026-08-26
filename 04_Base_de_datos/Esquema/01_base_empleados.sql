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
