package co.recuca.documental.dominio;

/**
 * Quién inició la solicitud de carga (columna {@code origen}). Duplicado a
 * propósito del homónimo de {@code co.recuca.empleados.dominio} (DEC-037,
 * mismo razonamiento que {@link EstadoDeSolicitud}).
 *
 * <p>Determina el estado con el que nace: la que genera el administrador nace
 * {@link EstadoDeSolicitud#VIGENTE} (CU-022); la que inicia el empleado nace
 * {@link EstadoDeSolicitud#PENDIENTE_DE_APROBACION} (CU-024, RN-05).</p>
 */
public enum OrigenDeSolicitud {
    ADMINISTRADOR,
    EMPLEADO
}
