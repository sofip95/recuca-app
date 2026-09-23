package co.recuca.documental.dominio;

/**
 * Obligatoriedad de un tipo de documento (RF-DOC-02, CU-020 paso 4).
 *
 * <p>{@code CONDICIONADO_AL_CARGO} es el único valor que exige una lista de
 * cargos no vacía (CU-020 paso 5, RN-10): la obligatoriedad condicionada se
 * resuelve contra el cargo del empleado, no contra un indicador global.</p>
 */
public enum ObligatoriedadDeDocumento {
    OBLIGATORIO,
    OPCIONAL,
    CONDICIONADO_AL_CARGO;

    public boolean exigeCargos() {
        return this == CONDICIONADO_AL_CARGO;
    }
}
