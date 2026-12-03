package co.recuca.firma.dominio;

import java.util.Objects;

/** Identificador técnico de una solicitud de firma (CU-122). */
public record SolicitudDeFirmaId(long valor) {

    public SolicitudDeFirmaId {
        if (valor <= 0) {
            throw new IllegalArgumentException("El identificador de la solicitud debe ser positivo");
        }
    }

    public static SolicitudDeFirmaId de(long valor) {
        return new SolicitudDeFirmaId(valor);
    }

    public static SolicitudDeFirmaId de(Long valor) {
        return new SolicitudDeFirmaId(Objects.requireNonNull(valor, "El identificador es obligatorio"));
    }

    @Override
    public String toString() {
        return Long.toString(valor);
    }
}
