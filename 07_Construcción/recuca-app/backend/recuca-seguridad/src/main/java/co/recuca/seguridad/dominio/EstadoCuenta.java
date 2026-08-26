package co.recuca.seguridad.dominio;

/**
 * Estado de la cuenta. Deriva del estado del empleado: solo los activos tienen
 * cuenta habilitada (RN-11). No existe un estado BLOQUEADA: el bloqueo por
 * intentos fallidos es temporal y se expresa con {@link Bloqueo}, no cambiando
 * el estado. Confundirlos haría que un desbloqueo automático tuviera que
 * adivinar a qué estado volver.
 */
public enum EstadoCuenta { HABILITADA, DESHABILITADA }
