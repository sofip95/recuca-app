-- ============================================================================
-- V3 · Contextos seguridad y compartido (MER §5, ABIERTO-30)
-- Recuca — SG de SST y RRHH · esquema físico v2.0 · PostgreSQL 18 (DEC-041)
-- Migración generada desde el esquema verificado; NO editar una migración ya
-- aplicada: los cambios van en una migración nueva (Flyway calcula la suma de
-- verificación de cada archivo y falla si un archivo aplicado cambia).
-- ============================================================================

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
