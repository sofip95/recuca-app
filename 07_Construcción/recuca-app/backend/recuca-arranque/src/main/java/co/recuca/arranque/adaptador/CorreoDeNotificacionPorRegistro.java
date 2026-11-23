package co.recuca.arranque.adaptador;

import co.recuca.compartido.dominio.CuentaAccesoId;
import co.recuca.notificaciones.aplicacion.puerto.CorreoDeNotificacion;
import co.recuca.seguridad.aplicacion.puerto.CuentaAccesoRepositorio;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * El canal de correo de CU-119 FA-01 (RF-USR-15): las notificaciones de
 * seguridad dirigidas al administrador salen, además de por la bandeja
 * interna, al correo de su cuenta.
 *
 * <p>Hasta DEC-205 esta clase solo escribía en la traza, porque el proyecto no
 * tenía infraestructura de correo. Desde DEC-205 envía de verdad por
 * {@link ServidorDeCorreo}; si no hay servidor configurado, sigue dejando la
 * advertencia en la traza en vez de fingir el envío. Conserva su nombre para
 * no mover el historial de la clase; el puerto exige que <b>nunca lance</b>
 * (FE-02).</p>
 */
@Component
public class CorreoDeNotificacionPorRegistro implements CorreoDeNotificacion {

    private static final Logger log = LoggerFactory.getLogger(CorreoDeNotificacionPorRegistro.class);

    private final ServidorDeCorreo correo;
    private final CuentaAccesoRepositorio cuentas;

    public CorreoDeNotificacionPorRegistro(ServidorDeCorreo correo, CuentaAccesoRepositorio cuentas) {
        this.correo = correo;
        this.cuentas = cuentas;
    }

    @Override
    public void enviar(CuentaAccesoId destinatarioCuentaId, String asunto, String cuerpo) {
        if (!correo.configurado()) {
            log.warn("Sin servidor de correo (RECUCA_SMTP_HOST) · CU-119 FA-01, RF-USR-15 · correo NO enviado a la "
                   + "cuenta {}: \"{}\"", destinatarioCuentaId, asunto);
            return;
        }
        try {
            String para = cuentas.porId(destinatarioCuentaId).map(c -> c.identificador().valor()).orElseThrow();
            correo.enviar(para, asunto + " · Recuca", cuerpo,
                    "<div style=\"font-family:Arial,Helvetica,sans-serif\"><p>" + ServidorDeCorreo.html(cuerpo)
                    + "</p></div>", null);
        } catch (RuntimeException e) {
            log.warn("CU-119 FE-02 · correo de seguridad no enviado a la cuenta {}: {}", destinatarioCuentaId,
                    e.getMessage());
        }
    }
}
