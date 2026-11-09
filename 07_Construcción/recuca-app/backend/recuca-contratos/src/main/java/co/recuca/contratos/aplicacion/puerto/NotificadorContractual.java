package co.recuca.contratos.aplicacion.puerto;

import co.recuca.contratos.dominio.Contrato;

/**
 * Avisos de M04 hacia el administrador (CU-119, M14).
 *
 * <p>DEC-156: mientras M14 no exista, se implementa con un adaptador de solo
 * registro (mismo precedente que {@code NotificadorDeSeguridad} en M01 y
 * {@code NotificadorDocumental} en M03) — el paso de notificar corre
 * completo, aunque el canal real todavía no lo entregue a nadie.</p>
 */
public interface NotificadorContractual {

    /** CU-037 paso 4 · un contrato alcanzó uno de los hitos de anticipación de su terminación. */
    void vencimientoProximo(Contrato contrato, short hitoCantidad, String hitoUnidad);

    /**
     * Ampliación de CU-037, a pedido directo de Sofía · el periodo de prueba
     * de un contrato alcanzó uno de los hitos de anticipación, o se cumple
     * hoy mismo ({@code hitoCantidad == 0}).
     */
    void periodoDePruebaPorVencer(Contrato contrato, short hitoCantidad, String hitoUnidad);

    /** CU-037 FE-02 · el recorrido falló al evaluar un contrato; se continúa con el siguiente. */
    void fallaEnLaVerificacion(Contrato contrato, String detalle);
}
