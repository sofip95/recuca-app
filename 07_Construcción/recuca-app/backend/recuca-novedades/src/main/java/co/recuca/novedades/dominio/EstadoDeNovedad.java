package co.recuca.novedades.dominio;

/**
 * DEC-032 · la solicitud radicada por el empleado y la novedad registrada por
 * el administrador son la misma fila en distinto estado.
 */
public enum EstadoDeNovedad {

    /** El empleado la radicó y espera decisión del administrador (CU-039). */
    PENDIENTE,

    /** Habilitada, con sus días — la registró el administrador o aprobó la solicitud (CU-040, CU-041). */
    APROBADA,

    /** El administrador la rechazó, con motivo conservado (CU-041). */
    RECHAZADA,

    /** El retiro del empleado la canceló (RN-14, CU-017). Terminal y automático. */
    CANCELADA_POR_RETIRO;

    /**
     * RN-14 · solo lo {@code PENDIENTE} se cancela al retirar al empleado.
     *
     * <p>A diferencia de {@code solicitud_habilitacion} de M02/M03 —donde
     * {@code VIGENTE} significa «habilitación activa que el empleado todavía
     * puede ejercer», y por eso también se cancela—, una novedad {@code
     * APROBADA} ya es un hecho decidido y registrado, no una habilitación
     * pendiente de uso: un permiso o unas vacaciones que el administrador ya
     * aprobó no dejan de haber ocurrido, o de estar por ocurrir, porque la
     * persona se retire después. Solo lo que todavía espera una decisión
     * ({@code PENDIENTE}) es lo que RN-14 llama «solicitud en curso».</p>
     */
    public boolean esCancelablePorRetiro() {
        return this == PENDIENTE;
    }
}
