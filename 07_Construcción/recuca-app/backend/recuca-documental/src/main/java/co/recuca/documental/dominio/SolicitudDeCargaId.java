package co.recuca.documental.dominio;

import java.util.Objects;

/** Identificador técnico de una solicitud de carga de documento (CU-022 a CU-025). */
public record SolicitudDeCargaId(long valor) {

    public SolicitudDeCargaId {
        if (valor <= 0) {
            throw new IllegalArgumentException("El identificador de solicitud debe ser positivo");
        }
    }

    public static SolicitudDeCargaId de(long valor) {
        return new SolicitudDeCargaId(valor);
    }

    public static SolicitudDeCargaId de(Long valor) {
        return new SolicitudDeCargaId(Objects.requireNonNull(valor, "El identificador es obligatorio"));
    }

    @Override
    public String toString() {
        return Long.toString(valor);
    }
}
