package co.recuca.biblioteca.aplicacion.puerto;

import co.recuca.compartido.dominio.CuentaAccesoId;

/**
 * Quién ejecuta la operación, con lo que el Anexo H exige de él.
 *
 * <p>Duplicado a propósito del homónimo de otros módulos: si este módulo lo
 * importara desde allí, dependería de ese contexto y la frontera entre
 * contextos delimitados dejaría de existir (Arquitectura.md §3).</p>
 */
public record ActorDeLaOperacion(CuentaAccesoId cuentaId, String rol, boolean conCuentaDeRespaldo) {

    public static ActorDeLaOperacion de(CuentaAccesoId cuentaId, String rol, boolean respaldo) {
        return new ActorDeLaOperacion(cuentaId, rol, respaldo);
    }
}
