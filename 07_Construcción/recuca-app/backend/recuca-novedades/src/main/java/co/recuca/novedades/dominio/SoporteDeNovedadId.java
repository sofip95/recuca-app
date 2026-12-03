package co.recuca.novedades.dominio;

import java.util.Objects;

/** Identificador técnico de un soporte documental de novedad (CU-043). */
public record SoporteDeNovedadId(long valor) {

    public SoporteDeNovedadId {
        if (valor <= 0) {
            throw new IllegalArgumentException("El identificador de soporte debe ser positivo");
        }
    }

    public static SoporteDeNovedadId de(long valor) {
        return new SoporteDeNovedadId(valor);
    }

    public static SoporteDeNovedadId de(Long valor) {
        return new SoporteDeNovedadId(Objects.requireNonNull(valor, "El identificador es obligatorio"));
    }

    @Override
    public String toString() {
        return Long.toString(valor);
    }
}
