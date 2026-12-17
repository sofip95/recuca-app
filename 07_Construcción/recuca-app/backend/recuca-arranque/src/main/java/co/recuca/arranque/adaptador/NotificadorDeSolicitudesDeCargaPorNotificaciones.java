package co.recuca.arranque.adaptador;

import co.recuca.compartido.dominio.CuentaAccesoId;
import co.recuca.documental.aplicacion.puerto.ActorDeLaOperacion;
import co.recuca.documental.aplicacion.puerto.NotificadorDeSolicitudesDeCarga;
import co.recuca.documental.dominio.SolicitudDeCargaDeDocumento;
import co.recuca.notificaciones.aplicacion.casodeuso.GenerarNotificacionPorEvento;
import co.recuca.notificaciones.aplicacion.casodeuso.GenerarNotificacionPorEvento.EventoNotificable;
import co.recuca.notificaciones.dominio.CanalDeNotificacion;
import co.recuca.notificaciones.dominio.TipoDeNotificacion;
import co.recuca.seguridad.aplicacion.puerto.CuentaAccesoRepositorio;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

/**
 * Implementación real del puerto de avisos del ciclo de solicitudes de carga
 * de M03 (DEC-164). Mismo mecanismo que {@link NotificadorDeSolicitudesPorNotificaciones}
 * para M02 — «el mismo mecanismo aplicado a objetos distintos» también aquí.
 */
@Component
public class NotificadorDeSolicitudesDeCargaPorNotificaciones implements NotificadorDeSolicitudesDeCarga {

    private static final Logger log =
            LoggerFactory.getLogger(NotificadorDeSolicitudesDeCargaPorNotificaciones.class);

    private final GenerarNotificacionPorEvento generar;
    private final CuentaAccesoRepositorio cuentas;
    private final TextosParaAvisos textos;

    public NotificadorDeSolicitudesDeCargaPorNotificaciones(GenerarNotificacionPorEvento generar,
                                                             CuentaAccesoRepositorio cuentas, TextosParaAvisos textos) {
        this.generar = generar;
        this.cuentas = cuentas;
        this.textos = textos;
    }

    @Override
    public void habilitacionConcedida(SolicitudDeCargaDeDocumento solicitud, ActorDeLaOperacion actor) {
        notificarAlEmpleado(solicitud, actor, "Documento habilitado para cargar",
                "El administrador lo habilitó a cargar un documento.");
    }

    @Override
    public void pendienteDeAprobacion(SolicitudDeCargaDeDocumento solicitud, ActorDeLaOperacion actor) {
        Optional<CuentaAccesoId> administrador = cuentas.administradorPrincipal().flatMap(c -> c.id());
        if (administrador.isEmpty()) {
            log.warn("CU-024/CU-119 · sin cuenta administradora principal: solicitud {} sin notificar",
                    solicitud.id().orElse(null));
            return;
        }
        emitir(administrador.get(), actor, "Solicitud de carga de documento pendiente",
                textos.nombreDe(solicitud.empleadoId()) + " pidió autorización para cargar un documento.", solicitud);
    }

    @Override
    public void resuelta(SolicitudDeCargaDeDocumento solicitud, ActorDeLaOperacion actor) {
        String estado = solicitud.estaVigente() ? "aprobada" : "rechazada";
        notificarAlEmpleado(solicitud, actor, "Solicitud de carga " + estado,
                "Su solicitud para cargar un documento fue " + estado + ".");
    }

    @Override
    public void recordatorioDePendiente(SolicitudDeCargaDeDocumento solicitud) {
        notificarAlEmpleado(solicitud, ActorDeLaOperacion.SISTEMA, "Documento pendiente de cargar",
                "Sigue pendiente de cargar un documento que se le habilitó hace más de 8 días.");
    }

    private void notificarAlEmpleado(SolicitudDeCargaDeDocumento solicitud, ActorDeLaOperacion actor, String titulo,
                                     String descripcion) {
        Optional<CuentaAccesoId> cuentaDelEmpleado = cuentas.porEmpleado(solicitud.empleadoId()).flatMap(c -> c.id());
        if (cuentaDelEmpleado.isEmpty()) {
            log.warn("CU-119 · el empleado {} no tiene cuenta de acceso: solicitud {} sin notificar",
                    solicitud.empleadoId(), solicitud.id().orElse(null));
            return;
        }
        emitir(cuentaDelEmpleado.get(), actor, titulo, descripcion, solicitud);
    }

    private void emitir(CuentaAccesoId destinatario, ActorDeLaOperacion actor, String titulo, String descripcion,
                        SolicitudDeCargaDeDocumento solicitud) {
        EventoNotificable evento = new EventoNotificable(TipoDeNotificacion.SOLICITUD_HABILITACION,
                List.of(destinatario), titulo, descripcion, "solicitud_habilitacion",
                solicitud.id().orElseThrow().valor(), CanalDeNotificacion.INTERNO);
        generar.ejecutar(evento, new co.recuca.notificaciones.aplicacion.puerto.ActorDeLaOperacion(
                actor.cuentaId(), actor.rol(), actor.conCuentaDeRespaldo()));
    }
}
