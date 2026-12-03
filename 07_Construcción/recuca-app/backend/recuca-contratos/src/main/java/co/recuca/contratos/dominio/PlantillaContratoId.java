package co.recuca.contratos.dominio;

import java.util.Objects;

/** Identificador de una plantilla de contrato (CU-036). */
public record PlantillaContratoId(long valor) {

    public PlantillaContratoId {
        if (valor <= 0) {
            throw new IllegalArgumentException("El identificador de plantilla debe ser positivo");
        }
    }

    public static PlantillaContratoId de(long valor) {
        return new PlantillaContratoId(valor);
    }

    public static PlantillaContratoId de(Long valor) {
        return new PlantillaContratoId(Objects.requireNonNull(valor, "El identificador es obligatorio"));
    }

    @Override
    public String toString() {
        return Long.toString(valor);
    }
}
