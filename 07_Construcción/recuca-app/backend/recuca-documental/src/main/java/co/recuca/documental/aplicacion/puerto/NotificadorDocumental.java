package co.recuca.documental.aplicacion.puerto;

import co.recuca.documental.dominio.DocumentoEmpleado;

/**
 * Avisos de M03 hacia el administrador (CU-119, M14).
 *
 * <p>DEC-156: mientras M14 no exista, se implementa con un adaptador de solo
 * registro (mismo precedente que {@code NotificadorDeSeguridad} en M01) — el
 * paso de notificar corre completo, aunque el canal real todavía no lo
 * entregue a nadie.</p>
 */
public interface NotificadorDocumental {

    /** CU-030 paso 4 · un documento alcanzó uno de los hitos de anticipación de su vencimiento. */
    void vencimientoProximo(DocumentoEmpleado documento, short hitoCantidad, String hitoUnidad);

    /** CU-030 FE-02 · el recorrido falló al evaluar un documento; se continúa con el siguiente. */
    void fallaEnLaVerificacion(DocumentoEmpleado documento, String detalle);
}
