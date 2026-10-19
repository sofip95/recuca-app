package co.recuca.biblioteca.dominio;

import java.util.Objects;

/** Identificador técnico de un archivo lógico de biblioteca (CU-109). */
public record ArchivoId(long valor) {

    public ArchivoId {
        if (valor <= 0) {
            throw new IllegalArgumentException("El identificador de archivo debe ser positivo");
        }
    }

    public static ArchivoId de(long valor) {
        return new ArchivoId(valor);
    }

    public static ArchivoId de(Long valor) {
        return new ArchivoId(Objects.requireNonNull(valor, "El identificador es obligatorio"));
    }

    @Override
    public String toString() {
        return Long.toString(valor);
    }
}
