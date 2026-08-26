-- ============================================================================
-- V7 · Contextos biblioteca, matrices y firma (MER §14 a §16)
-- Recuca — SG de SST y RRHH · esquema físico v2.0 · PostgreSQL 18 (DEC-041)
-- Migración generada desde el esquema verificado; NO editar una migración ya
-- aplicada: los cambios van en una migración nueva (Flyway calcula la suma de
-- verificación de cada archivo y falla si un archivo aplicado cambia).
-- ============================================================================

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
