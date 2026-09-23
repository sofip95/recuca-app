package co.recuca.contratos.dominio;

import java.util.Objects;

/** Identificador técnico de un contrato (CU-031). */
public record ContratoId(long valor) {

    public ContratoId {
        if (valor <= 0) {
            throw new IllegalArgumentException("El identificador de contrato debe ser positivo");
        }
    }

    public static ContratoId de(long valor) {
        return new ContratoId(valor);
    }

    public static ContratoId de(Long valor) {
        return new ContratoId(Objects.requireNonNull(valor, "El identificador es obligatorio"));
    }

    @Override
    public String toString() {
        return Long.toString(valor);
    }
}
