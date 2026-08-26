-- ============================================================================
-- V4 · Contexto documental y solicitudes (MER §7)
-- Recuca — SG de SST y RRHH · esquema físico v2.0 · PostgreSQL 18 (DEC-041)
-- Migración generada desde el esquema verificado; NO editar una migración ya
-- aplicada: los cambios van en una migración nueva (Flyway calcula la suma de
-- verificación de cada archivo y falla si un archivo aplicado cambia).
-- ============================================================================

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
