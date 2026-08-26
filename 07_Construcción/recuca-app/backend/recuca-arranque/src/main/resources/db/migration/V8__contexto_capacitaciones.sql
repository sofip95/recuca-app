-- ============================================================================
-- V8 · Contexto capacitaciones (MER §17)
-- Recuca — SG de SST y RRHH · esquema físico v2.0 · PostgreSQL 18 (DEC-041)
-- Migración generada desde el esquema verificado; NO editar una migración ya
-- aplicada: los cambios van en una migración nueva (Flyway calcula la suma de
-- verificación de cada archivo y falla si un archivo aplicado cambia).
-- ============================================================================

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
