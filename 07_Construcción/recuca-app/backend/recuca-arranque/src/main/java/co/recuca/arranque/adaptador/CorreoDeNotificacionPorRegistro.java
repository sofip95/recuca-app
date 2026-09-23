package co.recuca.arranque.adaptador;

import co.recuca.compartido.dominio.CuentaAccesoId;
import co.recuca.notificaciones.aplicacion.puerto.CorreoDeNotificacion;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * Implementación provisional del canal de correo de CU-119 FA-01 (RF-USR-15).
 *
 * <p><b>No es que M14 no exista</b> —ya existe, esta es su propia
 * implementación—: es que el proyecto no tiene todavía infraestructura de
 * correo (sin {@code spring-boot-starter-mail}, sin credenciales SMTP, sin
 * proveedor configurado). Añadirla es una decisión de operación —qué
 * proveedor, qué credenciales, dónde se custodian— que no le corresponde
 * tomar a esta tanda en silencio. Mismo criterio que {@code
 * NotificadorPorRegistro} (DEC-156): se deja escribiendo en la traza, no
 * vacío, para que la ausencia sea visible.</p>
 */
@Component
public class CorreoDeNotificacionPorRegistro implements CorreoDeNotificacion {

    private static final Logger log = LoggerFactory.getLogger(CorreoDeNotificacionPorRegistro.class);

    @Override
    public void enviar(CuentaAccesoId destinatarioCuentaId, String asunto, String cuerpo) {
        log.warn("PENDIENTE infraestructura de correo (CU-119 FA-01, RF-USR-15) · Correo NO enviado a la "
               + "cuenta {}: \"{}\"", destinatarioCuentaId, asunto);
    }
}
