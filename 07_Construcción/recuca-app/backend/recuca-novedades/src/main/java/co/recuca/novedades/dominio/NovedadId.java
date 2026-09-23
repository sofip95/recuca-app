package co.recuca.novedades.dominio;

import java.util.Objects;

/** Identificador técnico de una novedad de ausentismo (CU-040). */
public record NovedadId(long valor) {

    public NovedadId {
        if (valor <= 0) {
            throw new IllegalArgumentException("El identificador de novedad debe ser positivo");
        }
    }

    public static NovedadId de(long valor) {
        return new NovedadId(valor);
    }

    public static NovedadId de(Long valor) {
        return new NovedadId(Objects.requireNonNull(valor, "El identificador es obligatorio"));
    }

    @Override
    public String toString() {
        return Long.toString(valor);
    }
}
