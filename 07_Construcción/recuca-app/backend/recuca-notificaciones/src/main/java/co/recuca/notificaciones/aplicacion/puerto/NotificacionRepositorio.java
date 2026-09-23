package co.recuca.notificaciones.aplicacion.puerto;

import co.recuca.compartido.dominio.CuentaAccesoId;
import co.recuca.notificaciones.dominio.EstadoDeNotificacion;
import co.recuca.notificaciones.dominio.Notificacion;
import co.recuca.notificaciones.dominio.NotificacionId;
import co.recuca.notificaciones.dominio.TipoDeNotificacion;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

/** Puerto de persistencia de {@link Notificacion} ({@code notificaciones.notificacion}). */
public interface NotificacionRepositorio {

    /** Devuelve la notificación con el identificador ya asignado. */
    Notificacion guardar(Notificacion notificacion);

    Optional<Notificacion> porId(NotificacionId id);

    /**
     * CU-120 paso 2 · la bandeja de un destinatario, ordenada por fecha
     * descendente (con las no leídas destacadas en el orden, {@code
     * ix_notificacion_bandeja}). {@code tipo} y {@code estado} filtran
     * (FA-01) cuando no son nulos.
     */
    List<Notificacion> bandejaDe(CuentaAccesoId destinatarioCuentaId, TipoDeNotificacion tipo,
                                 EstadoDeNotificacion estado);

    /** CU-120 FA-03 · el indicador de pendientes que aparece en todas las pantallas. */
    long contarNoLeidas(CuentaAccesoId destinatarioCuentaId);

    /**
     * CU-120 FA-02 · marca como leídas todas las de {@code ids} que
     * pertenecen a {@code destinatarioCuentaId} (RN-09: las que no le
     * pertenecen se ignoran, nunca se marcan). Devuelve cuántas se marcaron.
     */
    int marcarVariasComoLeidas(List<NotificacionId> ids, CuentaAccesoId destinatarioCuentaId, Instant ahora);
}
