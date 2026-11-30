package co.recuca.compartido.auditoria;

/**
 * Catálogo cerrado de acciones auditables (Anexo H del Análisis de Requisitos v3.1).
 *
 * <p>Es una enumeración y no una tabla porque el catálogo lo fija el Anexo H y
 * ampliarlo exige tocar el código que emite el asiento: una acción que nadie
 * emite no aporta nada por estar en una tabla. La restricción {@code
 * ck_auditoria_accion} de la base solo comprueba la forma
 * ({@code ^[A-Z][A-Z0-9_]*$}); la lista real vive aquí.</p>
 *
 * <h2>Los literales son EXACTAMENTE los del Anexo H</h2>
 *
 * <p>Y conviene entender por qué importa tanto. La bitácora se conserva de forma
 * indefinida y se consulta filtrando por acción (CU-005 paso 3). Si el código
 * escribe {@code CONTRASENA_CAMBIADA} donde el Anexo H dice
 * {@code CONTRASENA_MODIFICADA}, la consulta que un auditor construya a partir del
 * documento no devolverá nada, y no habrá ningún error que lo delate: la
 * restricción de la base solo valida la forma del literal, no su pertenencia al
 * catálogo. Sería un silencio, que es la peor manera de fallar en una bitácora.</p>
 *
 * <p><b>Regla para los módulos siguientes:</b> antes de añadir una constante,
 * búsquela en el Anexo H y copie su literal. Si no está, va en el bloque de
 * ampliaciones de abajo y hay que añadirla también al Anexo H (DEC-073).</p>
 */
public enum AccionAuditable {

    // ================================================================
    // Literales del Anexo H, grupo «Acceso»
    // ================================================================
    SESION_INICIADA,
    SESION_CERRADA,
    AUTENTICACION_FALLIDA,
    CUENTA_BLOQUEADA,
    ACCESO_CON_CUENTA_DE_RESPALDO,

    /**
     * El administrador consultó la bitácora (CU-005, DEC-068). Auditar la consulta
     * de la auditoría parece recursivo y no lo es: la bitácora revela el
     * comportamiento de todo el personal, y saber quién la ha leído forma parte de
     * lo que RN-07 llama acciones críticas. Incorporado al anexo por DEC-073.
     */
    BITACORA_CONSULTADA,

    // ================================================================
    // Literales del Anexo H, grupo «Cuentas»
    // ================================================================
    CUENTA_CREADA,
    CUENTA_DESHABILITADA,
    CUENTA_REHABILITADA,
    IDENTIFICADOR_CORREGIDO,
    CONTRASENA_MODIFICADA,
    CONTRASENA_RESTABLECIDA,
    CREDENCIAL_INICIAL_REEMITIDA,
    CUENTAS_ADMINISTRADORAS_APROVISIONADAS,

    // Los tres siguientes se incorporaron al grupo «Cuentas» del anexo por DEC-073.

    /** El plazo de treinta días de la credencial inicial venció sin sustituirla (RF-USR-13). */
    CREDENCIAL_INICIAL_CADUCADA,

    /** Alguien pidió un enlace de recuperación (CU-128 pasos 3 y 4). */
    RECUPERACION_SOLICITADA,

    /** El enlace se usó y la contraseña quedó sustituida (CU-128 paso 8). */
    RECUPERACION_COMPLETADA,

    // ================================================================
    // Literales del Anexo H, grupo «Accesos denegados»
    // ================================================================
    ACCESO_NO_AUTORIZADO_RECHAZADO,

    // ================================================================
    // Literales del Anexo H, grupo «Empleados» — M02
    //
    // Copiados uno a uno del anexo. Atención al primero: el anexo dice
    // EMPLEADO_REGISTRADO, no EMPLEADO_CREADO, porque el verbo del patrón
    // OBJETO_VERBO_EN_PARTICIPIO es el mismo del nombre de CU-007.
    // ================================================================
    EMPLEADO_REGISTRADO,
    EMPLEADO_MODIFICADO,
    EMPLEADO_RETIRADO,
    EMPLEADO_REINTEGRADO,

    /**
     * Descarga del perfil sociodemográfico (CU-019). Se audita porque el informe
     * agrega datos del Anexo D que la Ley 1581 de 2012 art. 5 clasifica como
     * sensibles: saber quién se llevó ese archivo forma parte de poder responder
     * por él.
     */
    PERFIL_SOCIODEMOGRAFICO_DESCARGADO,

    // ================================================================
    // Literales del Anexo H, grupo «Catálogos» — la parte de M02
    //
    // Los PLANTILLA_* del grupo son de M04 (CU-036) y están más abajo, con
    // los de Contratos: DEC-201 reabrió CU-034/035/036 el 13 nov 2026.
    //
    // DEC-075: el literal específico manda cuando existe. CU-132 administra los
    // diez catálogos sobre un mismo mecanismo, pero emite TURNO_* cuando el
    // catálogo es TURNO y ELEMENTO_CATALOGO_* para los ocho del perfil
    // sociodemográfico. Quien audite «qué se tocó de los turnos» filtra por
    // TURNO_*; si todo se registrara como genérico, tendría que leer asiento por
    // asiento para saber a qué catálogo se refiere.
    // ================================================================
    CARGO_CREADO,
    CARGO_MODIFICADO,
    CARGO_DESACTIVADO,
    TURNO_CREADO,
    TURNO_MODIFICADO,
    TURNO_DESACTIVADO,
    ELEMENTO_CATALOGO_CREADO,
    ELEMENTO_CATALOGO_MODIFICADO,
    ELEMENTO_CATALOGO_DESACTIVADO,

    /**
     * CU-020 · el catálogo de tipos de documento, mismo mecanismo genérico que
     * los anteriores (DEC-075: literal específico, no uno compartido con
     * ELEMENTO_CATALOGO_*). Ya estaban transcritos en {@code AccionAuditableTest}
     * como parte del Anexo H; se activan aquí al construir M03.
     */
    TIPO_DOCUMENTO_CREADO,
    TIPO_DOCUMENTO_MODIFICADO,
    TIPO_DOCUMENTO_DESACTIVADO,

    // ================================================================
    // Literales del Anexo H, grupo «Solicitudes» — compartido con M03
    //
    // La tabla empleados.solicitud_habilitacion la usan CU-011 a CU-014 de M02
    // y las solicitudes documentales de M03; estos literales sirven a ambos.
    // ================================================================
    SOLICITUD_CREADA,
    SOLICITUD_APROBADA,
    SOLICITUD_RECHAZADA,
    SOLICITUD_ATENDIDA,
    SOLICITUD_CANCELADA_POR_RETIRO,

    // ================================================================
    // Literales del Anexo H, grupo «Documentos» — CU-021 a CU-029 de M03.
    //
    // Ya estaban transcritos en AccionAuditableTest; se activan aquí al
    // construir M03.
    // ================================================================

    /** Carga de un documento, por el administrador o por el empleado bajo solicitud (CU-021, CU-023). */
    DOCUMENTO_CARGADO,

    /** Descarga de un documento propio por el empleado (CU-027). */
    DOCUMENTO_DESCARGADO,

    /** Retiro lógico de la vista activa; el archivo y sus versiones se conservan (CU-026, RN-19). */
    DOCUMENTO_RETIRADO_DE_VISTA,

    /** Corrección del indicador o la fecha de vencimiento, sin recargar el archivo (CU-029, RF-DOC-08). */
    VENCIMIENTO_CORREGIDO,

    /** Consulta de una versión histórica por el administrador (CU-028). */
    VERSION_CONSULTADA,

    // ================================================================
    // Literales del Anexo H, grupo «Contratos» — M04 simplificado.
    //
    // Ya estaban transcritos en AccionAuditableTest. Solo se activan los
    // tres de CU-031/CU-032/CU-038: DOCUMENTO_CONTRATO_GENERADO y
    // CONTRATO_ENVIADO_A_FIRMA son de CU-034/CU-035, fuera de alcance de
    // este ciclo (DEC-097, dependen del flujo de firma de M15).
    // ================================================================

    /** Alta de un contrato laboral (CU-031). */
    CONTRATO_REGISTRADO,

    /** Renovación: nace un contrato nuevo enlazado al anterior (CU-032, RN-03). */
    CONTRATO_RENOVADO,

    /** Terminación de un contrato, sin que ello implique el retiro del empleado (CU-038). */
    CONTRATO_TERMINADO,

    /**
     * Corrección de la duración del periodo de prueba de un contrato, o su
     * retiro (ampliación de CU-031/CU-032, a pedido directo de Sofía, V25).
     */
    PERIODO_DE_PRUEBA_CORREGIDO,

    // CU-034, CU-035 y CU-036, reabiertos por DEC-201 (13 nov 2026). Estaban
    // transcritos en AccionAuditableTest desde el principio.

    /** Plantilla de contrato nueva, con su versión 1 (CU-036). */
    PLANTILLA_CREADA,

    /** Versión nueva de una plantilla; la anterior se conserva (CU-036 FA-02). */
    PLANTILLA_VERSIONADA,

    /** Plantilla retirada de la generación; los documentos ya generados no cambian (CU-036 FA-01). */
    PLANTILLA_DESACTIVADA,

    /** Documento del contrato generado desde una plantilla, o su fallo (CU-034, FE-03). */
    DOCUMENTO_CONTRATO_GENERADO,

    /** El contrato quedó en circulación para firma en M15 (CU-035, DEC-200). */
    CONTRATO_ENVIADO_A_FIRMA,

    // ================================================================
    // Literales del Anexo H, grupo «Procesos automáticos» — CU-030 de M03,
    // CU-037 de M04.
    //
    // Ya estaban transcritos en AccionAuditableTest, con un comentario que
    // decía que este grupo llegaba con M04/M14 — correcto en su momento
    // (cuando solo CU-020/CU-021 estaban construidos), pero CU-030 es en sí
    // mismo un proceso automático de M03, y el grupo es exactamente el suyo.
    // Se activó al construir CU-030; CU-037 (M04) reutiliza los mismos tres
    // literales, sin ninguno propio: «el mismo mecanismo aplicado a objetos
    // distintos» (M04.md), y la auditoría lo refleja igual.
    // ================================================================

    /** Ejecución completa del proceso, con sus totales (CU-030 paso 6, CU-037 paso 6, RN-07). */
    VERIFICACION_DE_VENCIMIENTOS_EJECUTADA,

    /** Un documento o contrato alcanzó un hito de anticipación de su vencimiento (CU-030 paso 4, CU-037 paso 4). */
    ALERTA_EMITIDA,

    /** El recorrido falló al evaluar un elemento; el proceso continúa con el siguiente (CU-030 FE-02, CU-037 FE-02). */
    PROCESO_PROGRAMADO_FALLIDO,

    // ================================================================
    // Grupo «Notificaciones» — M14, CU-119 y CU-121.
    //
    // El Anexo H del Análisis de Requisitos v3.1 no tenía un grupo para
    // M14: los 56 literales transcritos en AccionAuditableTest terminan en
    // «Accesos denegados» y ninguno cubre CU-119 paso 6 («el sistema
    // registra la emisión en la auditoría») ni CU-121 paso 6 («el sistema
    // registra el cambio ... conservando los valores anteriores»). Mismo
    // caso que DEC-073 con los tres literales de «Cuentas»: se amplía el
    // catálogo aquí, documentado en DEC-163, en vez de inventar un literal
    // sin registro de por qué existe.
    // ================================================================

    /** CU-119 paso 6 · una notificación se generó y quedó en la bandeja del destinatario. */
    NOTIFICACION_GENERADA,

    /** CU-119 FE-01 (destinatario sin cuenta habilitada) o FE-03 (fallo al almacenar). */
    NOTIFICACION_FALLIDA,

    /** CU-121 paso 6 · cambio de los hitos de anticipación, con los valores anteriores. */
    ANTICIPACION_CONFIGURADA,

    // ================================================================
    // Grupo «Novedades y tiempos» — M05.
    //
    // El Anexo H tampoco tenía un grupo para M05. Mismo mecanismo que
    // DEC-073 y DEC-163: se amplía el catálogo aquí, documentado en
    // DEC-166. No se reutilizan los literales SOLICITUD_* del grupo
    // «Solicitudes»: esos son específicos de empleados.solicitud_habilitacion
    // (M02/M03, DEC-075 — «el literal específico manda cuando existe»), y
    // novedades.novedad_ausentismo es una tabla distinta con su propia
    // máquina de estados (DEC-032).
    // ================================================================

    /** CU-039 · el empleado radicó una solicitud de ausentismo, pendiente de aprobación. */
    NOVEDAD_RADICADA,

    /**
     * El administrador la registró directamente (CU-040, CU-044) o aprobó
     * con días una solicitud radicada (CU-041 paso 4): en los tres casos la
     * novedad queda APROBADA con sus días completos.
     */
    NOVEDAD_REGISTRADA,

    /** CU-041 paso 5 · rechazo de una solicitud de ausentismo, con motivo conservado. */
    NOVEDAD_RECHAZADA,

    /** RN-14 · una solicitud de ausentismo pendiente se canceló por el retiro del empleado. */
    NOVEDAD_CANCELADA_POR_RETIRO,

    /** CU-043 · carga o reemplazo del soporte documental de una novedad. */
    SOPORTE_DE_NOVEDAD_CARGADO,

    /**
     * Descarga del soporte documental de una novedad (DEC-204), desde el
     * detalle del reporte de ausentismos (CU-117 paso 5). No estaba en el
     * Anexo H: hasta DEC-204 el soporte se subía pero no se podía descargar.
     * Se audita porque suele ser una incapacidad, dato de salud.
     */
    SOPORTE_DE_NOVEDAD_DESCARGADO,

    /** CU-045 paso 6 · ajuste del saldo de vacaciones, con el valor anterior conservado. */
    SALDO_DE_VACACIONES_AJUSTADO,

    /** CU-054 paso 7 · registro manual de una marcación o novedad desde el calendario. */
    MARCACION_MANUAL_REGISTRADA,

    /**
     * Descarga de la caracterización de ausentismo (RGH-008), a pedido
     * directo de Sofía: igual que {@code PERFIL_SOCIODEMOGRAFICO_DESCARGADO},
     * el archivo sale del sistema y lleva código de diagnóstico (dato de
     * salud, artículo 5 de la Ley 1581), así que la descarga se audita.
     */
    CARACTERIZACION_DE_AUSENTISMO_DESCARGADA,

    // ================================================================
    // El Anexo H tampoco tenía un grupo para M07. Mismo mecanismo que
    // DEC-073, DEC-163 y DEC-166: se amplía el catálogo aquí, documentado
    // en DEC-172.
    // ================================================================

    /**
     * CU-058 paso 6 · se estableció o reconfirmó la correspondencia entre un
     * identificador de dispositivo y un empleado. Cubre tanto la asignación
     * (FE-01 posible) como la reasignación (FA-02): el estado anterior
     * conservado en el asiento distingue una de otra.
     */
    MAPEO_IDENTIDAD_ASIGNADO,

    // ================================================================
    // Grupo «Biblioteca» — M11.
    //
    // El Anexo H tampoco tenía un grupo para M11. Mismo mecanismo que
    // DEC-073, DEC-163, DEC-166 y DEC-172: se amplía el catálogo aquí.
    // FA-03/FA-04 de CU-109 (exportar e importar estructuras comprimidas)
    // no se construyeron en esta tanda, así que no llevan literal propio
    // todavía.
    // ================================================================

    /** CU-107 paso 7 · alta de una biblioteca, con su carpeta raíz. */
    BIBLIOTECA_CREADA,

    /** CU-107 FA-01 (renombrar) o reactivación de una desactivada (mismo criterio que DEC-079). */
    BIBLIOTECA_MODIFICADA,

    /** CU-107 FA-02 · sale del menú activo; su contenido se conserva (RN-19). */
    BIBLIOTECA_DESACTIVADA,

    /** CU-108 paso 6 · alta de una carpeta o subcarpeta. */
    CARPETA_CREADA,

    /** CU-108 paso 3 (renombrar) o FA-01 (mover, con su descendencia). */
    CARPETA_MODIFICADA,

    /** CU-108 FA-02 · retiro de la vista activa; el contenido se conserva (RN-19). */
    CARPETA_RETIRADA_DE_VISTA,

    /**
     * CU-108 FA-03 · una carpeta antes retirada vuelve a quedar visible. No
     * estaba en el Anexo H original ni en DEC-172/DEC-185: se añade aquí, a
     * pedido directo de Sofía, para completar la contraparte de
     * CARPETA_RETIRADA_DE_VISTA que CU-108 no tenía (solo CU-110 FA-02 tenía
     * un "restaurar", y es sobre versiones de archivo, no sobre carpetas).
     */
    CARPETA_RESTAURADA,

    /** CU-109 paso 5, o FA-01 cuando el nombre ya existía y se incorpora como versión nueva. */
    ARCHIVO_CARGADO,

    /** CU-109 FA-02 · descarga de la versión vigente de un archivo. */
    ARCHIVO_DESCARGADO,

    /** CU-110 paso 4 · consulta de una versión histórica. */
    VERSION_DE_ARCHIVO_CONSULTADA,

    /** CU-110 FA-02 · restauración de una versión antigua como vigente; el historial no se revierte (INV-VAR-02). */
    VERSION_DE_ARCHIVO_RESTAURADA,

    // ================================================================
    // Grupo «Firma» — M15 (DEC-185). CONTRATO_ENVIADO_A_FIRMA y
    // DOCUMENTO_CONTRATO_GENERADO son del grupo «Contratos» (CU-034/035 de
    // M04, activados por DEC-201/DEC-202), no de este módulo.
    // ================================================================

    /** CU-122 paso 6 · el documento queda en circulación, pendiente de firma. */
    SOLICITUD_FIRMA_ENVIADA,

    /** CU-122 FE-03 · el proveedor no recibió el documento; no queda pendiente de firma. */
    SOLICITUD_FIRMA_ENVIO_FALLIDO,

    /** CU-123 paso 7 · todos los firmantes firmaron. */
    SOLICITUD_FIRMA_COMPLETADA,

    /** CU-123 FA-01 · un firmante rechaza; el motivo se conserva y la solicitud no se elimina (RN-19). */
    SOLICITUD_FIRMA_RECHAZADA,

    /** RN-14 · la solicitud se cancela como efecto del retiro del firmante, sin bloquearlo. */
    SOLICITUD_FIRMA_CANCELADA_POR_RETIRO,

    // ================================================================
    // Grupo «Capacitaciones» — M09 (DEC-205).
    //
    // El Anexo H v3.1 tampoco traía un grupo para M09. Mismo mecanismo que
    // DEC-073, DEC-163, DEC-166, DEC-172 y DEC-185: se amplía el catálogo
    // aquí. CU-071 a CU-083 piden auditar programar, generar y regenerar el
    // QR, convocar, cada asistencia (con su origen), el cuestionario, el
    // quiz, las evidencias, la capacitación externa y la inducción.
    // ================================================================

    ACTIVIDAD_PROGRAMADA,

    ACTIVIDAD_REPROGRAMADA,

    SESION_FECHA_DEFINIDA,

    QR_GENERADO,

    QR_REGENERADO,

    CONVOCATORIA_ENVIADA,

    CONVOCATORIA_REENVIADA,

    RECORDATORIO_ENVIADO,

    ASISTENCIA_CONFIRMADA_POR_QR,

    ASISTENCIA_REGISTRADA_MANUALMENTE,

    CUESTIONARIO_CONFIGURADO,

    CUESTIONARIO_RETIRADO,

    QUIZ_RESPONDIDO,

    EVIDENCIA_CARGADA,

    EVIDENCIA_RETIRADA_DE_VISTA,

    EVIDENCIA_DESCARGADA,

    OBSERVACIONES_REGISTRADAS,

    CAPACITACION_EXTERNA_REGISTRADA,

    CERTIFICADO_DESCARGADO,

    INDUCCION_CREADA,

    INDUCCION_MODIFICADA,

    INDUCCION_PRESENTADA,

    INDUCCION_REGISTRADA_MANUALMENTE,

    VERIFICACION_DE_EJECUCION_EJECUTADA;

    /** El literal exacto que se persiste. Explícito para que nadie lo derive de {@code toString()}. */
    public String literal() {
        return name();
    }
}
