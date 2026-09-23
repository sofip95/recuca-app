package co.recuca.arranque.persistencia;

import co.recuca.compartido.dominio.CuentaAccesoId;
import co.recuca.notificaciones.aplicacion.puerto.NotificacionRepositorio;
import co.recuca.notificaciones.dominio.CanalDeNotificacion;
import co.recuca.notificaciones.dominio.EstadoDeNotificacion;
import co.recuca.notificaciones.dominio.Notificacion;
import co.recuca.notificaciones.dominio.NotificacionId;
import co.recuca.notificaciones.dominio.TipoDeNotificacion;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

/** Traduce entre {@link Notificacion} y la fila de {@code notificaciones.notificacion}. */
@Repository
@Transactional
public class NotificacionAdaptador implements NotificacionRepositorio {

    private final NotificacionJpa jpa;

    public NotificacionAdaptador(NotificacionJpa jpa) {
        this.jpa = jpa;
    }

    @Override
    public Notificacion guardar(Notificacion notificacion) {
        NotificacionEntidad entidad = notificacion.id()
                .flatMap(id -> jpa.findById(id.valor()))
                .orElseGet(NotificacionEntidad::new);
        volcar(notificacion, entidad);
        return aDominio(jpa.saveAndFlush(entidad));
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Notificacion> porId(NotificacionId id) {
        return jpa.findById(id.valor()).map(this::aDominio);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Notificacion> bandejaDe(CuentaAccesoId destinatarioCuentaId, TipoDeNotificacion tipo,
                                        EstadoDeNotificacion estado) {
        return jpa.bandejaDe(destinatarioCuentaId.valor(), tipo == null ? null : tipo.name(),
                estado == null ? null : estado.name()).stream().map(this::aDominio).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public long contarNoLeidas(CuentaAccesoId destinatarioCuentaId) {
        return jpa.countByDestinatarioCuentaIdAndEstado(destinatarioCuentaId.valor(),
                EstadoDeNotificacion.NO_LEIDA.name());
    }

    @Override
    public int marcarVariasComoLeidas(List<NotificacionId> ids, CuentaAccesoId destinatarioCuentaId, Instant ahora) {
        if (ids == null || ids.isEmpty()) {
            return 0;
        }
        return jpa.marcarComoLeidas(ids.stream().map(NotificacionId::valor).toList(), destinatarioCuentaId.valor(),
                ahora);
    }

    private void volcar(Notificacion notificacion, NotificacionEntidad e) {
        e.setDestinatarioCuentaId(notificacion.destinatarioCuentaId().valor());
        e.setTipo(notificacion.tipo().name());
        e.setTitulo(notificacion.titulo());
        e.setDescripcion(notificacion.descripcion().orElse(null));
        e.setOrigenEntidadTipo(notificacion.origenEntidadTipo().orElse(null));
        e.setOrigenEntidadId(notificacion.origenEntidadId().orElse(null));
        e.setEstado(notificacion.estado().name());
        e.setCanal(notificacion.canal().name());
        e.setEmitidaEn(notificacion.emitidaEn());
        e.setLeidaEn(notificacion.leidaEn().orElse(null));
    }

    private Notificacion aDominio(NotificacionEntidad e) {
        return Notificacion.rehidratar(
                NotificacionId.de(e.getId()),
                CuentaAccesoId.de(e.getDestinatarioCuentaId()),
                TipoDeNotificacion.valueOf(e.getTipo()),
                e.getTitulo(),
                e.getDescripcion(),
                e.getOrigenEntidadTipo(),
                e.getOrigenEntidadId(),
                EstadoDeNotificacion.valueOf(e.getEstado()),
                CanalDeNotificacion.valueOf(e.getCanal()),
                e.getEmitidaEn(),
                e.getLeidaEn());
    }
}
