package co.recuca.arranque.adaptador;

import co.recuca.compartido.dominio.CuentaAccesoId;
import co.recuca.documental.aplicacion.puerto.NotificadorDocumental;
import co.recuca.documental.dominio.DocumentoEmpleado;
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
 * Implementación real del puerto de avisos de M03 (DEC-156, cerrado por
 * DEC-163): encamina {@link #vencimientoProximo} a la bandeja del
 * administrador principal a través de {@link GenerarNotificacionPorEvento}
 * (CU-119). Reemplaza al adaptador de solo registro que existía mientras
 * M14 no estaba construido.
 *
 * <p>{@link #fallaEnLaVerificacion} (CU-030 FE-02) sigue sin encaminarse a la
 * bandeja: ya queda en la bitácora con {@code PROCESO_PROGRAMADO_FALLIDO}
 * ({@code VerificarVencimientosDocumentales.registrarFallo}), y ninguna fila
 * de la tabla de eventos notificables de CU-119 cubre «fallo del proceso de
 * verificación» como un evento aparte que además deba llegar a la bandeja.
 * </p>
 */
@Component
public class NotificadorDocumentalPorNotificaciones implements NotificadorDocumental {

    private static final Logger log = LoggerFactory.getLogger(NotificadorDocumentalPorNotificaciones.class);

    private final GenerarNotificacionPorEvento generar;
    private final CuentaAccesoRepositorio cuentas;
    private final TextosParaAvisos textos;

    public NotificadorDocumentalPorNotificaciones(GenerarNotificacionPorEvento generar,
                                                  CuentaAccesoRepositorio cuentas, TextosParaAvisos textos) {
        this.generar = generar;
        this.cuentas = cuentas;
        this.textos = textos;
    }

    @Override
    public void vencimientoProximo(DocumentoEmpleado documento, short hitoCantidad, String hitoUnidad) {
        Optional<CuentaAccesoId> administrador = cuentas.administradorPrincipal().flatMap(c -> c.id());
        if (administrador.isEmpty()) {
            log.warn("CU-030/CU-119 · sin cuenta administradora principal: notificación de vencimiento del "
                   + "documento {} no emitida", documento.id().orElse(null));
            return;
        }

        LocalDate vencimiento = documento.fechaVencimiento().orElse(null);
        String titulo = "Documento próximo a vencer";
        String descripcion = "El documento «" + documento.nombre() + "» de " + textos.nombreDe(documento.empleadoId())
                + " vence el " + TextosParaAvisos.fecha(vencimiento) + " (aviso con "
                + TextosParaAvisos.plazo(hitoCantidad, hitoUnidad) + " de anticipación).";

        EventoNotificable evento = new EventoNotificable(TipoDeNotificacion.DOCUMENTO_PROXIMO_A_VENCER,
                List.of(administrador.get()), titulo, descripcion, "documento_empleado",
                documento.id().map(id -> id.valor()).orElse(null), CanalDeNotificacion.INTERNO);
        generar.ejecutar(evento, ActorDeLaOperacion.SISTEMA);
    }

    @Override
    public void fallaEnLaVerificacion(DocumentoEmpleado documento, String detalle) {
        log.warn("CU-030 FE-02 · fallo al verificar el vencimiento del documento {} — {} (ya en la bitácora "
               + "como PROCESO_PROGRAMADO_FALLIDO, no se encamina a la bandeja)", documento.id().orElse(null),
                detalle);
    }
}
