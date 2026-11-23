package co.recuca.capacitaciones.aplicacion.puerto;

import co.recuca.compartido.dominio.CuentaAccesoId;

/**
 * Quién ejecuta la operación, con lo que el Anexo H exige de él.
 *
 * <p>Duplicado a propósito del homónimo de otros módulos: importarlo de allí
 * haría depender a M09 de ese contexto (Arquitectura.md §3).</p>
 */
public record ActorDeLaOperacion(CuentaAccesoId cuentaId, String rol, boolean conCuentaDeRespaldo) {

    /** La tarea programada (convocatoria del día anterior, recordatorio, verificación diaria). */
    public static final ActorDeLaOperacion SISTEMA = new ActorDeLaOperacion(null, null, false);

    public static ActorDeLaOperacion de(CuentaAccesoId cuentaId, String rol, boolean respaldo) {
        return new ActorDeLaOperacion(cuentaId, rol, respaldo);
    }
}
