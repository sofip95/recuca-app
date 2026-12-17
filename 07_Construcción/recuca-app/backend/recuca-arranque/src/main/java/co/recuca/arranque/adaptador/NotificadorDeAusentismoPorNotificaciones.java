package co.recuca.arranque.adaptador;

import co.recuca.compartido.dominio.CuentaAccesoId;
import co.recuca.notificaciones.aplicacion.casodeuso.GenerarNotificacionPorEvento;
import co.recuca.notificaciones.aplicacion.casodeuso.GenerarNotificacionPorEvento.EventoNotificable;
import co.recuca.notificaciones.dominio.CanalDeNotificacion;
import co.recuca.notificaciones.dominio.TipoDeNotificacion;
import co.recuca.novedades.aplicacion.puerto.ActorDeLaOperacion;
import co.recuca.novedades.aplicacion.puerto.NotificadorDeAusentismo;
import co.recuca.novedades.dominio.NovedadDeAusentismo;
import co.recuca.seguridad.aplicacion.puerto.CuentaAccesoRepositorio;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

/**
 * Implementación real del puerto de avisos del ciclo de solicitudes de
 * ausentismo de M05 (DEC-166). Mismo mecanismo que {@code
 * NotificadorDeSolicitudes} (M02) y {@code NotificadorDeSolicitudesDeCarga}
 * (M03), DEC-164 — con dos tipos dedicados en vez de uno: {@code
 * SOLICITUD_AUSENTISMO_PENDIENTE} y {@code SOLICITUD_AUSENTISMO_RESUELTA}
 * ya existían en {@code TipoDeNotificacion} desde M14 (DEC-163), separados
 * en vez de un {@code SOLICITUD_HABILITACION} genérico porque la tabla de
 * eventos de CU-119 los lista como dos filas distintas, a diferencia de la
 * fila única de M02/M03.
 */
@Component
public class NotificadorDeAusentismoPorNotificaciones implements NotificadorDeAusentismo {

    private static final Logger log = LoggerFactory.getLogger(NotificadorDeAusentismoPorNotificaciones.class);

    private final GenerarNotificacionPorEvento generar;
    private final CuentaAccesoRepositorio cuentas;
    private final TextosParaAvisos textos;

    public NotificadorDeAusentismoPorNotificaciones(GenerarNotificacionPorEvento generar,
                                                    CuentaAccesoRepositorio cuentas, TextosParaAvisos textos) {
        this.generar = generar;
        this.cuentas = cuentas;
        this.textos = textos;
    }

    @Override
    public void pendienteDeAprobacion(NovedadDeAusentismo solicitud, ActorDeLaOperacion actor) {
        Optional<CuentaAccesoId> administrador = cuentas.administradorPrincipal().flatMap(c -> c.id());
        if (administrador.isEmpty()) {
            log.warn("CU-039/CU-119 · sin cuenta administradora principal: solicitud {} sin notificar",
                    solicitud.id().orElse(null));
            return;
        }
        emitir(TipoDeNotificacion.SOLICITUD_AUSENTISMO_PENDIENTE, administrador.get(), actor,
                "Solicitud de ausentismo pendiente",
                textos.nombreDe(solicitud.empleadoId()) + " radicó una solicitud de "
                + TextosParaAvisos.tipo(solicitud.tipo()) + " del " + TextosParaAvisos.fecha(solicitud.fechaInicio())
                + " al " + TextosParaAvisos.fecha(solicitud.fechaFin()) + ".", solicitud);
    }

    @Override
    public void resuelta(NovedadDeAusentismo solicitud, ActorDeLaOperacion actor) {
        Optional<CuentaAccesoId> cuentaDelEmpleado = cuentas.porEmpleado(solicitud.empleadoId()).flatMap(c -> c.id());
        if (cuentaDelEmpleado.isEmpty()) {
            log.warn("CU-119 · el empleado {} no tiene cuenta de acceso: solicitud {} sin notificar",
                    solicitud.empleadoId(), solicitud.id().orElse(null));
            return;
        }
        String estado = solicitud.estado().name().equals("APROBADA") ? "aprobada" : "rechazada";
        emitir(TipoDeNotificacion.SOLICITUD_AUSENTISMO_RESUELTA, cuentaDelEmpleado.get(), actor,
                "Solicitud de ausentismo " + estado,
                "Su solicitud de " + TextosParaAvisos.tipo(solicitud.tipo()) + " fue " + estado + "."
                // DEC-213 · el empleado no tiene otra pantalla donde leer por qué.
                + solicitud.motivoResolucion().map(m -> " Motivo: " + m).orElse(""), solicitud);
    }

    private void emitir(TipoDeNotificacion tipo, CuentaAccesoId destinatario, ActorDeLaOperacion actor, String titulo,
                        String descripcion, NovedadDeAusentismo solicitud) {
        EventoNotificable evento = new EventoNotificable(tipo, List.of(destinatario), titulo, descripcion,
                "novedad_ausentismo", solicitud.id().orElseThrow().valor(), CanalDeNotificacion.INTERNO);
        generar.ejecutar(evento, new co.recuca.notificaciones.aplicacion.puerto.ActorDeLaOperacion(
                actor.cuentaId(), actor.rol(), actor.conCuentaDeRespaldo()));
    }
}
