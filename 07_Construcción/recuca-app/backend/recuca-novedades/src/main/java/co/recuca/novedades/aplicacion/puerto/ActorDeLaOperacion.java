package co.recuca.novedades.aplicacion.puerto;

import co.recuca.compartido.dominio.CuentaAccesoId;

/**
 * Quién ejecuta la operación, con lo que el Anexo H exige de él.
 *
 * <p>Duplicado a propósito del homónimo de los demás módulos: si este
 * dependiera de otro para tomarlo prestado, la frontera entre contextos
 * dejaría de existir (Arquitectura.md §3).</p>
 */
public record ActorDeLaOperacion(CuentaAccesoId cuentaId, String rol, boolean conCuentaDeRespaldo) {

    /** Para procesos programados y reacciones a eventos, donde no hay persona detrás. */
    public static final ActorDeLaOperacion SISTEMA = new ActorDeLaOperacion(null, null, false);

    public static ActorDeLaOperacion de(CuentaAccesoId cuentaId, String rol, boolean respaldo) {
        return new ActorDeLaOperacion(cuentaId, rol, respaldo);
    }
}
