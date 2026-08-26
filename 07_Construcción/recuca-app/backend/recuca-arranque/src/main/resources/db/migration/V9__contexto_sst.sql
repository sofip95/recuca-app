-- ============================================================================
-- V9 · Contexto SST (MER §18)
-- Recuca — SG de SST y RRHH · esquema físico v2.0 · PostgreSQL 18 (DEC-041)
-- Migración generada desde el esquema verificado; NO editar una migración ya
-- aplicada: los cambios van en una migración nueva (Flyway calcula la suma de
-- verificación de cada archivo y falla si un archivo aplicado cambia).
-- ============================================================================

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
