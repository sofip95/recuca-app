package co.recuca.arranque.adaptador;

import co.recuca.documental.aplicacion.puerto.NotificadorDocumental;
import co.recuca.documental.dominio.DocumentoEmpleado;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * Implementación provisional del puerto de avisos de M03 (DEC-156), mismo
 * patrón que {@link NotificadorPorRegistro} para M01: escribe en la traza con
 * el prefijo {@code PENDIENTE M14/...} en vez de dejar el paso vacío, para
 * que la ausencia de la notificación real sea visible mientras M14 no exista.
 */
@Component
public class NotificadorDocumentalPorRegistro implements NotificadorDocumental {

    private static final Logger log = LoggerFactory.getLogger(NotificadorDocumentalPorRegistro.class);

    @Override
    public void vencimientoProximo(DocumentoEmpleado documento, short hitoCantidad, String hitoUnidad) {
        log.warn("PENDIENTE M14/RF-NOT-07 · Aviso no enviado: vencimiento próximo del documento {} "
               + "(tipo {}, empleado {}), hito {} {}",
                documento.id().orElse(null), documento.tipoDocumentoId(), documento.empleadoId(),
                hitoCantidad, hitoUnidad);
    }

    @Override
    public void fallaEnLaVerificacion(DocumentoEmpleado documento, String detalle) {
        log.warn("PENDIENTE M14/RF-NOT-07 · Aviso no enviado: fallo al verificar el vencimiento del "
               + "documento {} — {}", documento.id().orElse(null), detalle);
    }
}
