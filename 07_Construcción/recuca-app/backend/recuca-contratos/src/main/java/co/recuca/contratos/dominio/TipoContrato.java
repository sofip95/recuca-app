package co.recuca.contratos.dominio;

/**
 * Modalidad contractual del Anexo A (RF-CON-01), lista cerrada de seis
 * valores. Coincide exactamente con {@code ck_contrato_tipo}.
 */
public enum TipoContrato {
    TERMINO_FIJO_TIEMPO_PARCIAL,
    TERMINO_FIJO_PRESENCIAL,
    TERMINO_FIJO_INFERIOR_A_UN_ANO,
    TERMINO_INDEFINIDO_TIEMPO_PARCIAL,
    TERMINO_INDEFINIDO,
    OCASIONAL_ACCIDENTAL_TRANSITORIO;

    /**
     * CU-031 FA-01, FE-04: los indefinidos nunca llevan fecha de
     * terminación; los demás siempre la exigen (no podrían alertar su
     * vencimiento sin ella). Coincide con {@code ck_contrato_indefinido} y
     * {@code ck_contrato_fijo}.
     */
    public boolean esIndefinido() {
        return this == TERMINO_INDEFINIDO || this == TERMINO_INDEFINIDO_TIEMPO_PARCIAL;
    }
}
