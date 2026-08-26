package co.recuca.empleados.dominio;

/**
 * Quién inició la solicitud (columna {@code origen} de
 * {@code empleados.solicitud_habilitacion}).
 *
 * <p>No es información decorativa: <b>determina el estado con el que nace</b>. La
 * que genera el administrador nace {@code VIGENTE} porque él ya decidió (CU-011);
 * la que inicia el empleado nace {@code PENDIENTE_DE_APROBACION} porque pedir no
 * es ser autorizado (CU-012 criterio 1, RN-02). La base lo respalda con
 * {@code ck_solicitud_origen_estado}, que impide una solicitud del administrador
 * en espera de aprobación: sería una espera sin nadie a quien esperar.</p>
 */
public enum OrigenDeSolicitud {

    /** La generó el administrador para habilitar al empleado (CU-011). */
    ADMINISTRADOR,

    /** La inició el empleado y necesita aprobación (CU-012). */
    EMPLEADO
}
