package co.recuca.documental.dominio;

/**
 * Estado de una solicitud de carga de documento (columna {@code estado} de
 * {@code empleados.solicitud_habilitacion}, restringida por {@code
 * ck_solicitud_estado} — compartida con las de M02, DEC-037).
 *
 * <p>Duplicado a propósito del homónimo de {@code co.recuca.empleados.dominio}:
 * mismo concepto, mismos cinco valores, misma columna de la base, pero dos
 * agregados distintos en dos contextos que no se conocen entre sí
 * (Arquitectura.md §3). Ver el razonamiento completo en el original.</p>
 */
public enum EstadoDeSolicitud {

    /** El empleado la inició y espera decisión del administrador (CU-024). */
    PENDIENTE_DE_APROBACION,

    /** Habilita al empleado a cargar ese tipo de documento, aquí y ahora (CU-022, CU-025). */
    VIGENTE,

    /** El empleado ya cargó el documento y la solicitud se cerró (CU-023). */
    ATENDIDA,

    /** El administrador la rechazó, conservando su motivo (CU-025 criterio 2). */
    RECHAZADA,

    /** El retiro del empleado la canceló (RN-14). Terminal y automático. */
    CANCELADA_POR_RETIRO;

    public boolean estaEnCurso() {
        return this == PENDIENTE_DE_APROBACION || this == VIGENTE;
    }

    public boolean esTerminal() {
        return !estaEnCurso();
    }
}
