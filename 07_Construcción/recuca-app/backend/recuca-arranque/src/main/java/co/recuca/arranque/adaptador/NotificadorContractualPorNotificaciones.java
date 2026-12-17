package co.recuca.arranque.adaptador;

import co.recuca.compartido.dominio.CuentaAccesoId;
import co.recuca.contratos.aplicacion.puerto.NotificadorContractual;
import co.recuca.contratos.dominio.Contrato;
import co.recuca.notificaciones.aplicacion.casodeuso.GenerarNotificacionPorEvento;
import co.recuca.notificaciones.aplicacion.casodeuso.GenerarNotificacionPorEvento.EventoNotificable;
import co.recuca.notificaciones.aplicacion.puerto.ActorDeLaOperacion;
import co.recuca.notificaciones.dominio.CanalDeNotificacion;
import co.recuca.notificaciones.dominio.TipoDeNotificacion;
import co.recuca.seguridad.aplicacion.puerto.CuentaAccesoRepositorio;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/**
 * Implementación real del puerto de avisos de M04 (DEC-156, cerrado por
 * DEC-163). Mismo mecanismo que {@link NotificadorDocumentalPorNotificaciones}
 * para M03 — «el mismo mecanismo aplicado a objetos distintos» también aquí.
 */
@Component
public class NotificadorContractualPorNotificaciones implements NotificadorContractual {

    private static final Logger log = LoggerFactory.getLogger(NotificadorContractualPorNotificaciones.class);

    private final GenerarNotificacionPorEvento generar;
    private final CuentaAccesoRepositorio cuentas;
    private final TextosParaAvisos textos;

    public NotificadorContractualPorNotificaciones(GenerarNotificacionPorEvento generar,
                                                   CuentaAccesoRepositorio cuentas, TextosParaAvisos textos) {
        this.generar = generar;
        this.cuentas = cuentas;
        this.textos = textos;
    }

    @Override
    public void vencimientoProximo(Contrato contrato, short hitoCantidad, String hitoUnidad) {
        Optional<CuentaAccesoId> administrador = cuentas.administradorPrincipal().flatMap(c -> c.id());
        if (administrador.isEmpty()) {
            log.warn("CU-037/CU-119 · sin cuenta administradora principal: notificación de vencimiento del "
                   + "contrato {} no emitida", contrato.id().orElse(null));
            return;
        }

        LocalDate terminacion = contrato.fechaTerminacion().orElse(null);
        String titulo = "Contrato próximo a vencer";
        String descripcion = "El contrato " + TextosParaAvisos.tipo(contrato.tipo()) + " de "
                + textos.nombreDe(contrato.empleadoId()) + " termina el " + TextosParaAvisos.fecha(terminacion)
                + " (aviso con " + TextosParaAvisos.plazo(hitoCantidad, hitoUnidad) + " de anticipación).";

        EventoNotificable evento = new EventoNotificable(TipoDeNotificacion.CONTRATO_PROXIMO_A_VENCER,
                List.of(administrador.get()), titulo, descripcion, "contrato",
                contrato.id().map(id -> id.valor()).orElse(null), CanalDeNotificacion.INTERNO);
        generar.ejecutar(evento, ActorDeLaOperacion.SISTEMA);
    }

    @Override
    public void periodoDePruebaPorVencer(Contrato contrato, short hitoCantidad, String hitoUnidad) {
        Optional<CuentaAccesoId> administrador = cuentas.administradorPrincipal().flatMap(c -> c.id());
        if (administrador.isEmpty()) {
            log.warn("CU-037 ampliado/CU-119 · sin cuenta administradora principal: notificación de periodo de "
                   + "prueba del contrato {} no emitida", contrato.id().orElse(null));
            return;
        }

        LocalDate finPeriodoDePrueba = contrato.fechaFinPeriodoDePrueba().orElse(null);
        String titulo;
        String descripcion;
        if (hitoCantidad == 0) {
            titulo = "Periodo de prueba cumplido hoy";
            descripcion = "El periodo de prueba de " + textos.nombreDe(contrato.empleadoId()) + " se cumple hoy ("
                    + TextosParaAvisos.fecha(finPeriodoDePrueba) + "). Decida si confirma o termina el vínculo.";
        } else {
            titulo = "Periodo de prueba próximo a vencer";
            descripcion = "El periodo de prueba de " + textos.nombreDe(contrato.empleadoId()) + " vence el "
                    + TextosParaAvisos.fecha(finPeriodoDePrueba) + " (aviso con "
                    + TextosParaAvisos.plazo(hitoCantidad, hitoUnidad) + " de anticipación).";
        }

        EventoNotificable evento = new EventoNotificable(TipoDeNotificacion.PERIODO_DE_PRUEBA_POR_VENCER,
                List.of(administrador.get()), titulo, descripcion, "contrato",
                contrato.id().map(id -> id.valor()).orElse(null), CanalDeNotificacion.INTERNO);
        generar.ejecutar(evento, ActorDeLaOperacion.SISTEMA);
    }

    @Override
    public void fallaEnLaVerificacion(Contrato contrato, String detalle) {
        log.warn("CU-037 FE-02 · fallo al verificar el vencimiento del contrato {} — {} (ya en la bitácora "
               + "como PROCESO_PROGRAMADO_FALLIDO, no se encamina a la bandeja)", contrato.id().orElse(null),
                detalle);
    }
}
