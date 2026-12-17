package co.recuca.arranque.adaptador;

import co.recuca.compartido.dominio.CuentaAccesoId;
import co.recuca.empleados.aplicacion.puerto.ActorDeLaOperacion;
import co.recuca.empleados.aplicacion.puerto.NotificadorDeSolicitudes;
import co.recuca.empleados.dominio.SolicitudDeActualizacion;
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
 * Implementación real del puerto de avisos del ciclo de solicitudes de M02
 * (DEC-164). Mismo mecanismo que los tres notificadores de DEC-163: resuelve
 * el destinatario contra {@code CuentaAccesoRepositorio} (disponible en
 * recuca-arranque, no en recuca-empleados) y delega en {@code
 * GenerarNotificacionPorEvento}.
 */
@Component
public class NotificadorDeSolicitudesPorNotificaciones implements NotificadorDeSolicitudes {

    private static final Logger log = LoggerFactory.getLogger(NotificadorDeSolicitudesPorNotificaciones.class);

    private final GenerarNotificacionPorEvento generar;
    private final CuentaAccesoRepositorio cuentas;
    private final TextosParaAvisos textos;

    public NotificadorDeSolicitudesPorNotificaciones(GenerarNotificacionPorEvento generar,
                                                      CuentaAccesoRepositorio cuentas, TextosParaAvisos textos) {
        this.generar = generar;
        this.cuentas = cuentas;
        this.textos = textos;
    }

    @Override
    public void habilitacionConcedida(SolicitudDeActualizacion solicitud, ActorDeLaOperacion actor) {
        notificarAlEmpleado(solicitud, actor, "Datos habilitados para actualizar",
                "El administrador lo habilitó a actualizar " + etiquetaDeCampos(solicitud) + ".");
    }

    @Override
    public void pendienteDeAprobacion(SolicitudDeActualizacion solicitud, ActorDeLaOperacion actor) {
        Optional<CuentaAccesoId> administrador = cuentas.administradorPrincipal().flatMap(c -> c.id());
        if (administrador.isEmpty()) {
            log.warn("CU-012/CU-119 · sin cuenta administradora principal: solicitud {} sin notificar",
                    solicitud.id().orElse(null));
            return;
        }
        emitir(TipoDeNotificacion.SOLICITUD_HABILITACION, administrador.get(), actor,
                "Solicitud de actualización de datos pendiente",
                textos.nombreDe(solicitud.empleadoId()) + " pidió autorización para actualizar " + etiquetaDeCampos(solicitud) + ".",
                solicitud.id().orElseThrow().valor());
    }

    @Override
    public void resuelta(SolicitudDeActualizacion solicitud, ActorDeLaOperacion actor) {
        String estado = solicitud.estaVigente() ? "aprobada" : "rechazada";
        notificarAlEmpleado(solicitud, actor, "Solicitud de actualización " + estado,
                "Su solicitud para actualizar " + etiquetaDeCampos(solicitud) + " fue " + estado + ".");
    }

    @Override
    public void recordatorioDePendiente(SolicitudDeActualizacion solicitud) {
        notificarAlEmpleado(solicitud, ActorDeLaOperacion.SISTEMA, "Actualización de datos pendiente",
                "Sigue pendiente de actualizar " + etiquetaDeCampos(solicitud)
                + " que se le habilitó hace más de 8 días.");
    }

    private void notificarAlEmpleado(SolicitudDeActualizacion solicitud, ActorDeLaOperacion actor, String titulo,
                                     String descripcion) {
        Optional<CuentaAccesoId> cuentaDelEmpleado = cuentas.porEmpleado(solicitud.empleadoId()).flatMap(c -> c.id());
        if (cuentaDelEmpleado.isEmpty()) {
            log.warn("CU-119 · el empleado {} no tiene cuenta de acceso: solicitud {} sin notificar",
                    solicitud.empleadoId(), solicitud.id().orElse(null));
            return;
        }
        emitir(TipoDeNotificacion.SOLICITUD_HABILITACION, cuentaDelEmpleado.get(), actor, titulo, descripcion,
                solicitud.id().orElseThrow().valor());
    }

    private void emitir(TipoDeNotificacion tipo, CuentaAccesoId destinatario, ActorDeLaOperacion actor,
                        String titulo, String descripcion, long solicitudId) {
        EventoNotificable evento = new EventoNotificable(tipo, List.of(destinatario), titulo, descripcion,
                "solicitud_habilitacion", solicitudId, CanalDeNotificacion.INTERNO);
        generar.ejecutar(evento, new co.recuca.notificaciones.aplicacion.puerto.ActorDeLaOperacion(
                actor.cuentaId(), actor.rol(), actor.conCuentaDeRespaldo()));
    }

    private static String etiquetaDeCampos(SolicitudDeActualizacion solicitud) {
        return solicitud.campos().size() == 1 ? "1 campo" : solicitud.campos().size() + " campos";
    }
}
