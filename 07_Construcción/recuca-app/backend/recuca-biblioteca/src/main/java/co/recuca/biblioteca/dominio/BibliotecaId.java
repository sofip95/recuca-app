package co.recuca.biblioteca.dominio;

import java.util.Objects;

/** Identificador técnico de una biblioteca documental (CU-107). */
public record BibliotecaId(long valor) {

    public BibliotecaId {
        if (valor <= 0) {
            throw new IllegalArgumentException("El identificador de biblioteca debe ser positivo");
        }
    }

    public static BibliotecaId de(long valor) {
        return new BibliotecaId(valor);
    }

    public static BibliotecaId de(Long valor) {
        return new BibliotecaId(Objects.requireNonNull(valor, "El identificador es obligatorio"));
    }

    @Override
    public String toString() {
        return Long.toString(valor);
    }
}
