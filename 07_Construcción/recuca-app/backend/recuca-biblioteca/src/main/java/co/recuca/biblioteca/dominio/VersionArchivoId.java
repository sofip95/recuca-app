package co.recuca.biblioteca.dominio;

import java.util.Objects;

/** Identificador técnico de una versión de archivo de biblioteca (CU-110). */
public record VersionArchivoId(long valor) {

    public VersionArchivoId {
        if (valor <= 0) {
            throw new IllegalArgumentException("El identificador de versión debe ser positivo");
        }
    }

    public static VersionArchivoId de(long valor) {
        return new VersionArchivoId(valor);
    }

    public static VersionArchivoId de(Long valor) {
        return new VersionArchivoId(Objects.requireNonNull(valor, "El identificador es obligatorio"));
    }

    @Override
    public String toString() {
        return Long.toString(valor);
    }
}
