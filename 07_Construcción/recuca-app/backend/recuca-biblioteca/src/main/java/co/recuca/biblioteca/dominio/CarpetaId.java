package co.recuca.biblioteca.dominio;

import java.util.Objects;

/** Identificador técnico de una carpeta de biblioteca (CU-108). */
public record CarpetaId(long valor) {

    public CarpetaId {
        if (valor <= 0) {
            throw new IllegalArgumentException("El identificador de carpeta debe ser positivo");
        }
    }

    public static CarpetaId de(long valor) {
        return new CarpetaId(valor);
    }

    public static CarpetaId de(Long valor) {
        return new CarpetaId(Objects.requireNonNull(valor, "El identificador es obligatorio"));
    }

    @Override
    public String toString() {
        return Long.toString(valor);
    }
}
