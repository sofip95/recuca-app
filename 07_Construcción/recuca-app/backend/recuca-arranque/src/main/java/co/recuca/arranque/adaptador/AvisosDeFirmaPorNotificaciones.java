package co.recuca.arranque.adaptador;

import co.recuca.compartido.dominio.CuentaAccesoId;
import co.recuca.compartido.evento.SolicitudDeFirmaEnviada;
import co.recuca.firma.aplicacion.puerto.SolicitudDeFirmaRepositorio;
import co.recuca.firma.dominio.Firmante;
import co.recuca.firma.dominio.SolicitudDeFirma;
import co.recuca.firma.dominio.SolicitudDeFirmaId;
import co.recuca.notificaciones.aplicacion.casodeuso.GenerarNotificacionPorEvento;
import co.recuca.notificaciones.aplicacion.casodeuso.GenerarNotificacionPorEvento.EventoNotificable;
import co.recuca.notificaciones.aplicacion.puerto.ActorDeLaOperacion;
import co.recuca.notificaciones.dominio.CanalDeNotificacion;
import co.recuca.notificaciones.dominio.TipoDeNotificacion;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

/**
 * CU-122 paso 7 · el aviso de «documento pendiente de firma» en la bandeja
 * interna de cada firmante (DEC-205). {@code FIRMA_PENDIENTE} existía en
 * {@code TipoDeNotificacion} desde M14 sin que nadie lo emitiera.
 *
 * <p>El correo con el enlace para firmar lo envía el adaptador de OpenSign
 * ({@link ProveedorDeFirmaDigitalOpenSign}), por el SMTP de Recuca cuando lo
 * hay. Este aviso no lo reemplaza: dice que llegó y dónde verlo. Un fallo aquí
 * no deshace la solicitud, que ya quedó enviada.</p>
 */
@Component
public class AvisosDeFirmaPorNotificaciones {

    private static final Logger log = LoggerFactory.getLogger(AvisosDeFirmaPorNotificaciones.class);

    private final SolicitudDeFirmaRepositorio solicitudes;
    private final GenerarNotificacionPorEvento generar;

    public AvisosDeFirmaPorNotificaciones(SolicitudDeFirmaRepositorio solicitudes, GenerarNotificacionPorEvento generar) {
        this.solicitudes = solicitudes;
        this.generar = generar;
    }

    @EventListener
    public void alEnviarseAFirma(SolicitudDeFirmaEnviada evento) {
        try {
            Optional<SolicitudDeFirma> solicitud = solicitudes.porId(SolicitudDeFirmaId.de(evento.solicitudFirmaId()));
            if (solicitud.isEmpty()) return;
            String nombre = solicitud.get().nombreDocumento().orElse("un documento");
            List<CuentaAccesoId> destinatarios = solicitud.get().firmantes().stream().map(Firmante::cuentaId).toList();
            generar.ejecutar(new EventoNotificable(TipoDeNotificacion.FIRMA_PENDIENTE, destinatarios,
                    "Documento pendiente de firma: " + nombre,
                    "Le enviamos al correo el enlace para revisar y firmar «" + nombre + "». En «Mis firmas» puede "
                    + "consultar el estado.", "solicitud_firma", evento.solicitudFirmaId(), CanalDeNotificacion.INTERNO),
                    ActorDeLaOperacion.SISTEMA);
        } catch (RuntimeException e) {
            log.error("Solicitud de firma {}: no se pudo generar el aviso de firma pendiente. La solicitud se "
                    + "mantiene.", evento.solicitudFirmaId(), e);
        }
    }
}
