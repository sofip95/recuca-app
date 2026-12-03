package co.recuca.documental.aplicacion.puerto;

import co.recuca.compartido.dominio.CuentaAccesoId;

/**
 * Quién ejecuta la operación, con lo que el Anexo H exige de él.
 *
 * <p>Duplicado a propósito del homónimo de {@code
 * co.recuca.empleados.aplicacion.puerto}: si este módulo lo importara desde
 * allí, dependería de M02 y la frontera entre contextos dejaría de existir
 * (mismo razonamiento documentado en el original).</p>
 */
public record ActorDeLaOperacion(CuentaAccesoId cuentaId, String rol, boolean conCuentaDeRespaldo) {

    /** Para procesos programados y para la puesta en marcha, donde no hay persona detrás. */
    public static final ActorDeLaOperacion SISTEMA = new ActorDeLaOperacion(null, null, false);

    public static ActorDeLaOperacion de(CuentaAccesoId cuentaId, String rol, boolean respaldo) {
        return new ActorDeLaOperacion(cuentaId, rol, respaldo);
    }
}
