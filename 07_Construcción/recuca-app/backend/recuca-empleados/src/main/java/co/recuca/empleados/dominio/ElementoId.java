package co.recuca.empleados.dominio;

import java.util.Objects;

/** Identificador técnico de un valor de catálogo. */
public record ElementoId(long valor) {

    public ElementoId {
        if (valor <= 0) {
            throw new IllegalArgumentException("El identificador de elemento debe ser positivo");
        }
    }

    public static ElementoId de(long valor) {
        return new ElementoId(valor);
    }

    public static ElementoId de(Long valor) {
        return new ElementoId(Objects.requireNonNull(valor, "El identificador es obligatorio"));
    }

    @Override
    public String toString() {
        return Long.toString(valor);
    }
}
