package co.recuca.arranque.adaptador;

import co.recuca.contratos.aplicacion.puerto.NotificadorContractual;
import co.recuca.contratos.dominio.Contrato;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * Implementación provisional del puerto de avisos de M04 (DEC-156), mismo
 * patrón que {@link NotificadorPorRegistro} (M01) y
 * {@link NotificadorDocumentalPorRegistro} (M03): escribe en la traza con el
 * prefijo {@code PENDIENTE M14/...} en vez de dejar el paso vacío.
 */
@Component
public class NotificadorContractualPorRegistro implements NotificadorContractual {

    private static final Logger log = LoggerFactory.getLogger(NotificadorContractualPorRegistro.class);

    @Override
    public void vencimientoProximo(Contrato contrato, short hitoCantidad, String hitoUnidad) {
        log.warn("PENDIENTE M14/RF-NOT-07 · Aviso no enviado: vencimiento próximo del contrato {} "
               + "(tipo {}, empleado {}), hito {} {}",
                contrato.id().orElse(null), contrato.tipo(), contrato.empleadoId(), hitoCantidad, hitoUnidad);
    }

    @Override
    public void fallaEnLaVerificacion(Contrato contrato, String detalle) {
        log.warn("PENDIENTE M14/RF-NOT-07 · Aviso no enviado: fallo al verificar el vencimiento del "
               + "contrato {} — {}", contrato.id().orElse(null), detalle);
    }
}
