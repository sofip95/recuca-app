package co.recuca.contratos.dominio;

/**
 * Estado del contrato (RN-03). Sin estado «vencido»: un contrato cuya fecha
 * de terminación pasó se muestra como vencido, pero conserva {@code VIGENTE}
 * hasta que se registre expresamente su terminación (CU-038) o su renovación
 * (CU-032, DEC-031).
 */
public enum EstadoDelContrato {
    VIGENTE,
    TERMINADO,
    TERMINADO_POR_RENOVACION
}
