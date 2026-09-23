package co.recuca.documental.dominio;

import java.util.Objects;

/** Identificador técnico de un documento del empleado (CU-021). */
public record DocumentoId(long valor) {

    public DocumentoId {
        if (valor <= 0) {
            throw new IllegalArgumentException("El identificador de documento debe ser positivo");
        }
    }

    public static DocumentoId de(long valor) {
        return new DocumentoId(valor);
    }

    public static DocumentoId de(Long valor) {
        return new DocumentoId(Objects.requireNonNull(valor, "El identificador es obligatorio"));
    }

    @Override
    public String toString() {
        return Long.toString(valor);
    }
}
