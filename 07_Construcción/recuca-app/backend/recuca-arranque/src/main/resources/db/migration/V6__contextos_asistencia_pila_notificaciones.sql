-- ============================================================================
-- V6 · Contextos asistencia, seguridad social y notificaciones (MER §10 a §12)
-- Recuca — SG de SST y RRHH · esquema físico v2.0 · PostgreSQL 18 (DEC-041)
-- Migración generada desde el esquema verificado; NO editar una migración ya
-- aplicada: los cambios van en una migración nueva (Flyway calcula la suma de
-- verificación de cada archivo y falla si un archivo aplicado cambia).
-- ============================================================================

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
