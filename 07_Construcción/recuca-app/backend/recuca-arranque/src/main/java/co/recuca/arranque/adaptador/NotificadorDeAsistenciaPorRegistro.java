package co.recuca.arranque.adaptador;

import co.recuca.asistencia.aplicacion.puerto.NotificadorDeAsistencia;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * CU-057 FE-02 · de solo registro (mismo criterio que {@code
 * CorreoDeNotificacionPorRegistro}, DEC-156): conectarlo a la bandeja real
 * de M14 exige ampliar {@code notificaciones.notificacion_tipo}, y no era
 * necesario para la primera sincronización real.
 */
@Component
public class NotificadorDeAsistenciaPorRegistro implements NotificadorDeAsistencia {

    private static final Logger log = LoggerFactory.getLogger(NotificadorDeAsistenciaPorRegistro.class);

    @Override
    public void fallaDeAutenticacion(String detalle) {
        log.error("PENDIENTE bandeja de M14 (CU-057 FE-02) · Fallo de autenticación con Hikvision, "
                + "NO notificado al administrador todavía: {}", detalle);
    }

    @Override
    public void sinSincronizacionPrevia(String detalle) {
        log.error("PENDIENTE bandeja de M14 (CU-057) · La sincronización programada no pudo correr "
                + "(sin una primera sincronización manual exitosa), NO notificado al administrador todavía: {}",
                detalle);
    }
}
