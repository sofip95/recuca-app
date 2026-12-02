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
            ayudante.setText(conPieDeTexto(texto), conDiseno(html));
            if (imagen != null) {
                ayudante.addInline(imagen.id(), new ByteArrayResource(imagen.png()), "image/png");
            }
            remitente.send(mensaje);
        } catch (MessagingException | MailException e) {
            throw new FalloDeCorreo("El servidor de correo rechazó el envío: " + e.getClass().getSimpleName(), e);
        }
    }

    /** Pie de todos los correos (DEC-209): quién lo envía y que no se responde. */
    static final String PIE = "Recuca · Recorrido de la Cultura Cafetera. Este es un correo automático: por favor "
            + "no lo responda. Si tiene dudas, comuníquese con el área de Talento Humano.";

    /** El texto plano con el mismo pie que el HTML. */
    static String conPieDeTexto(String texto) {
        return (texto == null ? "" : texto.strip()) + "\n\n--\n" + PIE;
    }

    /**
     * DEC-209 · el mismo diseño para todos los correos del sistema: encabezado
     * con el nombre, el contenido de quien llama y el pie. Estilos en línea y
     * tablas simples, que es lo que respetan los clientes de correo.
     */
    static String conDiseno(String contenido) {
        return "<div style=\"background:#f3f4f6;padding:24px 12px\">"
                + "<div style=\"max-width:560px;margin:0 auto;background:#ffffff;border-radius:8px;overflow:hidden;"
                + "font-family:Arial,Helvetica,sans-serif;color:#1f2937;font-size:15px;line-height:1.5\">"
                + "<div style=\"background:#14382c;color:#ffffff;padding:16px 24px;font-size:20px;font-weight:bold\">"
                + "Recuca</div>"
                + "<div style=\"padding:24px\">" + (contenido == null ? "" : contenido) + "</div>"
                + "<div style=\"padding:16px 24px;border-top:1px solid #e5e7eb;color:#6b7280;font-size:12px\">"
                + html(PIE) + "</div>"
                + "</div></div>";
    }

    /** Texto plano a párrafos HTML: una línea en blanco separa párrafos; un salto simple, línea. */
    public static String parrafos(String texto) {
        if (texto == null || texto.isBlank()) return "";
        StringBuilder sb = new StringBuilder();
        for (String parrafo : texto.strip().split("\\n\\s*\\n")) {
            sb.append("<p style=\"margin:0 0 12px\">").append(html(parrafo).replace("\n", "<br>")).append("</p>");
        }
        return sb.toString();
    }

    /** Un enlace con forma de botón, para la acción principal del correo. */
    public static String boton(String enlace, String texto) {
        return "<p style=\"margin:20px 0\"><a href=\"" + html(enlace) + "\" style=\"background:#2f6f5e;color:#ffffff;"
                + "padding:10px 18px;border-radius:6px;text-decoration:none;font-weight:bold;display:inline-block\">"
                + html(texto) + "</a></p>";
    }

    /** Escapa texto para meterlo en el HTML del correo. */
    public static String html(String texto) {
        if (texto == null) return "";
        return texto.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;");
    }
}
