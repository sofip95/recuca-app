package co.recuca.documental.dominio;

import java.util.Objects;

/** Identificador técnico de un tipo de documento (CU-020). */
public record TipoDocumentoId(long valor) {

    public TipoDocumentoId {
        if (valor <= 0) {
            throw new IllegalArgumentException("El identificador de tipo de documento debe ser positivo");
        }
    }

    public static TipoDocumentoId de(long valor) {
        return new TipoDocumentoId(valor);
    }

    public static TipoDocumentoId de(Long valor) {
        return new TipoDocumentoId(Objects.requireNonNull(valor, "El identificador es obligatorio"));
    }

    @Override
    public String toString() {
        return Long.toString(valor);
    }
}
