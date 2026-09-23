package co.recuca.notificaciones.dominio;

/**
 * Los tipos de evento notificable de la tabla de CU-119, literal a literal de
 * {@code ck_notificacion_tipo}.
 *
 * <p><b>No todos los tipos se emiten todavía.</b> {@code
 * SOLICITUD_AUSENTISMO_PENDIENTE}, {@code SOLICITUD_AUSENTISMO_RESUELTA}
 * (M05), {@code EXAMEN_MEDICO_PROXIMO} (M10) y {@code ACTIVIDAD_PROGRAMADA}
 * (M09) pertenecen a módulos que este ciclo no construye o construye después
 * (DEC-147: M14 → M05 → M11; M09 y M10 fuera de alcance, DEC-097). {@code
 * SOLICITUD_HABILITACION} (M02/M03, el ciclo de {@code
 * empleados.solicitud_habilitacion}) tampoco se emite todavía: ese ciclo se
 * construyó antes de que M14 existiera y no quedó con un puerto «PENDIENTE
 * M14» a la espera, a diferencia de seguridad (M01), documentos (M03 CU-030)
 * y contratos (M04 CU-037); conectarlo es trabajo futuro, natural cuando se
 * construya M05 y haya que tocar de todos modos el mismo ciclo de
 * solicitudes. {@code FIRMA_PENDIENTE} y {@code RETIRO_PROCESADO} no
 * corresponden a ninguna fila de la tabla de eventos notificables de CU-119
 * y quedan sin emisor conocido.</p>
 */
public enum TipoDeNotificacion {
    CONTRATO_PROXIMO_A_VENCER,
    DOCUMENTO_PROXIMO_A_VENCER,
    SOLICITUD_AUSENTISMO_PENDIENTE,
    SOLICITUD_AUSENTISMO_RESUELTA,
    EXAMEN_MEDICO_PROXIMO,
    ACTIVIDAD_PROGRAMADA,
    SOLICITUD_HABILITACION,
    SEGURIDAD_DE_CUENTA,
    FIRMA_PENDIENTE,
    RETIRO_PROCESADO
}
