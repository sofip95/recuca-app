package co.recuca.empleados.dominio;

/**
 * Estado de una solicitud de habilitación (columna {@code estado}, restringida
 * por {@code ck_solicitud_estado}).
 *
 * <p><b>Ninguno de los tres finales es un borrado</b> (RN-19): una solicitud
 * atendida, rechazada o cancelada sigue existiendo y sigue consultable. El rol de
 * la aplicación ni siquiera tiene privilegio de {@code DELETE} sobre esta tabla,
 * de modo que un borrado fallaría en la base aunque alguien lo escribiera.</p>
 *
 * <h2>Por qué «en curso» son dos estados y no uno</h2>
 *
 * <p>Una solicitud está sin resolver tanto si el administrador ya la aprobó
 * ({@link #VIGENTE}) como si el empleado la pidió y espera respuesta
 * ({@link #PENDIENTE_DE_APROBACION}). Los dos hay que cancelarlos al retirar al
 * empleado (RN-14), y son exactamente los dos que recoge el índice parcial
 * {@code ix_solicitud_en_curso}.</p>
 */
public enum EstadoDeSolicitud {

    /** El empleado la inició y espera decisión del administrador (CU-012). */
    PENDIENTE_DE_APROBACION,

    /** Habilita al empleado sobre sus campos, aquí y ahora (CU-011, CU-013). */
    VIGENTE,

    /** El empleado ya ejecutó la actualización y la solicitud se cerró (CU-014). */
    ATENDIDA,

    /** El administrador la rechazó, conservando su motivo (CU-013 criterio 2). */
    RECHAZADA,

    /**
     * El retiro del empleado la canceló (RN-14, CU-004).
     *
     * <p>Es terminal y automático, y <b>no hay operación de dominio que lleve
     * aquí</b>: la cancelación la ejecuta CU-017 en una sola sentencia sobre todas
     * las solicitudes en curso del empleado, porque es un efecto en bloque y no la
     * decisión de una solicitud concreta. El agregado solo necesita reconocer el
     * estado para negarse a resolver una solicitud que ya lo tiene (CU-013
     * FE-01).</p>
     */
    CANCELADA_POR_RETIRO;

    /** Si la solicitud todavía puede cambiar de estado. */
    public boolean estaEnCurso() {
        return this == PENDIENTE_DE_APROBACION || this == VIGENTE;
    }

    /** Si ya no admite ninguna operación. */
    public boolean esTerminal() {
        return !estaEnCurso();
    }
}
