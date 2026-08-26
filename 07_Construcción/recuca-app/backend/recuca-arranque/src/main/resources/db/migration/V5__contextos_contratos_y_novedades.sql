-- ============================================================================
-- V5 · Contextos contratos y novedades (MER §8 y §9)
-- Recuca — SG de SST y RRHH · esquema físico v2.0 · PostgreSQL 18 (DEC-041)
-- Migración generada desde el esquema verificado; NO editar una migración ya
-- aplicada: los cambios van en una migración nueva (Flyway calcula la suma de
-- verificación de cada archivo y falla si un archivo aplicado cambia).
-- ============================================================================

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
