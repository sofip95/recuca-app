package co.recuca.documental.dominio;

import java.util.Objects;

/** Identificador técnico de una versión de documento (CU-021, CU-028). */
public record VersionDocumentoId(long valor) {

    public VersionDocumentoId {
        if (valor <= 0) {
            throw new IllegalArgumentException("El identificador de versión debe ser positivo");
        }
    }

    public static VersionDocumentoId de(long valor) {
        return new VersionDocumentoId(valor);
    }

    public static VersionDocumentoId de(Long valor) {
        return new VersionDocumentoId(Objects.requireNonNull(valor, "El identificador es obligatorio"));
    }

    @Override
    public String toString() {
        return Long.toString(valor);
    }
}
