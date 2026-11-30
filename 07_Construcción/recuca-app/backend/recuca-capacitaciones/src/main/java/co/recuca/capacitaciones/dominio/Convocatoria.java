package co.recuca.capacitaciones.dominio;

import co.recuca.compartido.dominio.CuentaAccesoId;
import co.recuca.compartido.dominio.EmpleadoId;

import java.time.Instant;

/**
 * Un envío de la convocatoria de una sesión a un empleado (CU-074), con el
 * resultado de cada canal. {@code enviadaPor} nulo: la tarea programada.
 */
public record Convocatoria(Long id, long sesionId, EmpleadoId empleadoId, TipoDeConvocatoria tipo,
                           ResultadoDeNotificacion notificacion, ResultadoDeCorreo correo, String detalle,
                           Instant enviadaEn, CuentaAccesoId enviadaPor) {

    /** El correo no llegó (CU-074 criterio 3): fallido o sin servidor configurado. */
    public boolean correoNoEnviado() {
        return correo != ResultadoDeCorreo.ENVIADO;
    }
}
