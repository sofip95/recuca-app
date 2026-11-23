package co.recuca.notificaciones.dominio;

/**
 * Los tipos de evento notificable de la tabla de CU-119, literal a literal de
 * {@code ck_notificacion_tipo}.
 *
 * <p>{@code ACTIVIDAD_PROGRAMADA} lo emite M09 desde DEC-205 (CU-074, RF-NOT-05),
 * junto con los dos tipos de la inducción que añadió V28.</p>
 *
 * <p><b>No todos los tipos se emiten todavía.</b> {@code
 * SOLICITUD_AUSENTISMO_PENDIENTE}, {@code SOLICITUD_AUSENTISMO_RESUELTA}
 * (M05), {@code EXAMEN_MEDICO_PROXIMO} (M10) y {@code ACTIVIDAD_PROGRAMADA}
 * (M09) pertenecen a módulos que este ciclo no construye o construye después
 * (DEC-147: M14 → M05 → M11; M09 y M10 fuera de alcance, DEC-097). {@code
 * SOLICITUD_HABILITACION} (M02/M03, el ciclo de {@code
 * empleados.solicitud_habilitacion}) sí se emite, desde DEC-164:
 * {@code NotificadorDeSolicitudes} (M02) y {@code
 * NotificadorDeSolicitudesDeCarga} (M03) cubren las tres direcciones — CU-011
 * y CU-022 notifican al empleado que quedó habilitado, CU-012 y CU-024
 * notifican al administrador que hay una solicitud pendiente, CU-013 y CU-025
 * notifican al empleado el desenlace—. {@code FIRMA_PENDIENTE} y {@code
 * RETIRO_PROCESADO} no corresponden a ninguna fila de la tabla de eventos
 * notificables de CU-119 y quedan sin emisor conocido.</p>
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
    RETIRO_PROCESADO,
    PERIODO_DE_PRUEBA_POR_VENCER,
    /** M09 · inducción pendiente para el empleado (CU-082, DEC-205). */
    INDUCCION_PENDIENTE,
    /** M09 · resultado de una inducción, al administrador (CU-082 paso 6, DEC-205). */
    RESULTADO_DE_INDUCCION
}
