package co.recuca.notificaciones.dominio;

/**
 * {@code INTERNO_Y_CORREO} es la única excepción al canal de RF-NOT-06
 * (FA-01, RF-USR-15): existe porque un administrador bloqueado no puede leer
 * su bandeja interna.
 */
public enum CanalDeNotificacion {
    INTERNO,
    INTERNO_Y_CORREO
}
