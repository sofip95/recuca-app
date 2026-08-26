package co.recuca.empleados.dominio;

import java.util.Objects;

/** Identificador técnico de un cargo. */
public record CargoId(long valor) {

    public CargoId {
        if (valor <= 0) {
            throw new IllegalArgumentException("El identificador de cargo debe ser positivo");
        }
    }

    public static CargoId de(long valor) {
        return new CargoId(valor);
    }

    public static CargoId de(Long valor) {
        return new CargoId(Objects.requireNonNull(valor, "El identificador es obligatorio"));
    }

    @Override
    public String toString() {
        return Long.toString(valor);
    }
}
