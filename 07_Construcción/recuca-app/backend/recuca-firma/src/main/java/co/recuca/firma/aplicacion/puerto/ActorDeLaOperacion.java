package co.recuca.firma.aplicacion.puerto;

import co.recuca.compartido.dominio.CuentaAccesoId;

/**
 * Quién ejecuta la operación, con lo que el Anexo H exige de él.
 *
 * <p>Duplicado a propósito del homónimo de {@code co.recuca.contratos
 * .aplicacion.puerto} y de otros módulos: si este módulo lo importara desde
 * otro, dependería de él y la frontera entre contextos dejaría de existir
 * (DEC-066).</p>
 */
public record ActorDeLaOperacion(CuentaAccesoId cuentaId, String rol, boolean conCuentaDeRespaldo) {

    /** Para el sondeo programado (CU-123) y la cancelación por retiro (RN-14), donde no hay persona detrás. */
    public static final ActorDeLaOperacion SISTEMA = new ActorDeLaOperacion(null, null, false);

    public static ActorDeLaOperacion de(CuentaAccesoId cuentaId, String rol, boolean respaldo) {
        return new ActorDeLaOperacion(cuentaId, rol, respaldo);
    }
}
