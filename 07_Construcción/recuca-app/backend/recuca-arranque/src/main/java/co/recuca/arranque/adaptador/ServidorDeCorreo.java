package co.recuca.arranque.adaptador;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.mail.MailException;
import org.springframework.mail.javamail.JavaMailSenderImpl;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.util.Properties;

/**
 * El correo real del sistema, por SMTP (DEC-205).
 *
 * <h2>Opcional, y nunca simulado</h2>
 *
 * <p>Sin {@code RECUCA_SMTP_HOST} no se crea el remitente y {@link #configurado()}
 * responde falso: quien llama registra el envío como «no configurado» (CU-074
 * FE-02) o como fallido (CU-128 FE-04). Nunca se finge un envío. El backend
 * arranca igual: el correo no es imprescindible para el resto del sistema.</p>
 *
 * <p>En desarrollo apunta al MailHog que ya corre con OpenSign (SMTP en el
 * puerto 1026, buzón en http://localhost:8026). En producción hace falta un
 * proveedor con credenciales, que es una decisión de operación pendiente.</p>
 *
 * <p>No se usa la autoconfiguración de Spring ({@code spring.mail.*}): con ella
 * un despliegue sin servidor fallaría en cada envío con una excepción de
 * conexión en vez de decirlo de entrada.</p>
 */
@Component
public class ServidorDeCorreo {

    /** El envío no salió. El mensaje no incluye credenciales ni el contenido. */
    public static class FalloDeCorreo extends RuntimeException {
        public FalloDeCorreo(String mensaje, Throwable causa) {
            super(mensaje, causa);
        }
    }

    /** Una imagen incrustada en el HTML y referida como {@code cid:<id>}. */
    public record Incrustada(String id, byte[] png) {}

    private final JavaMailSenderImpl remitente;
    private final String direccionRemitente;

    public ServidorDeCorreo(@Value("${recuca.correo.smtp-host:}") String host,
                            @Value("${recuca.correo.smtp-puerto:587}") String puerto,
                            @Value("${recuca.correo.usuario:}") String usuario,
                            @Value("${recuca.correo.clave:}") String clave,
                            @Value("${recuca.correo.starttls:false}") String starttls,
                            @Value("${recuca.correo.remitente:no-responder@recuca.local}") String direccionRemitente) {
        this.direccionRemitente = direccionRemitente == null || direccionRemitente.isBlank()
                ? "no-responder@recuca.local" : direccionRemitente.strip();
        if (host == null || host.isBlank()) {
            this.remitente = null;
            return;
        }
        JavaMailSenderImpl r = new JavaMailSenderImpl();
        r.setHost(host.strip());
        r.setPort(puerto == null || puerto.isBlank() ? 587 : Integer.parseInt(puerto.strip()));
        r.setDefaultEncoding(StandardCharsets.UTF_8.name());
        Properties p = r.getJavaMailProperties();
        if (usuario != null && !usuario.isBlank()) {
            r.setUsername(usuario);
            r.setPassword(clave);
            p.put("mail.smtp.auth", "true");
        }
        p.put("mail.smtp.starttls.enable", String.valueOf("true".equalsIgnoreCase(starttls == null ? "" : starttls.strip())));
        p.put("mail.smtp.connectiontimeout", "5000");
        p.put("mail.smtp.timeout", "10000");
        p.put("mail.smtp.writetimeout", "10000");
        this.remitente = r;
    }

    public boolean configurado() {
        return remitente != null;
    }

    /**
     * Envía un correo con texto plano y HTML, y opcionalmente una imagen
     * incrustada. Lanza {@link FalloDeCorreo} si no está configurado o si el
     * servidor lo rechaza.
     */
    public void enviar(String para, String asunto, String texto, String html, Incrustada imagen) {
        if (remitente == null) {
            throw new FalloDeCorreo("El sistema no tiene servidor de correo configurado (RECUCA_SMTP_HOST).", null);
        }
        try {
            MimeMessage mensaje = remitente.createMimeMessage();
            MimeMessageHelper ayudante = new MimeMessageHelper(mensaje, true, StandardCharsets.UTF_8.name());
            ayudante.setFrom(direccionRemitente);
            ayudante.setTo(para);
            ayudante.setSubject(asunto);
            ayudante.setText(texto, html);
            if (imagen != null) {
                ayudante.addInline(imagen.id(), new ByteArrayResource(imagen.png()), "image/png");
            }
            remitente.send(mensaje);
        } catch (MessagingException | MailException e) {
            throw new FalloDeCorreo("El servidor de correo rechazó el envío: " + e.getClass().getSimpleName(), e);
        }
    }

    /** Escapa texto para meterlo en el HTML del correo. */
    public static String html(String texto) {
        if (texto == null) return "";
        return texto.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;");
    }
}
