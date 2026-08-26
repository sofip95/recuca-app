package co.recuca.empleados.dominio;

import java.util.Objects;

/** Identificador técnico de una solicitud de habilitación. */
public record SolicitudId(long valor) {

    public SolicitudId {
        if (valor <= 0) {
            throw new IllegalArgumentException("El identificador de solicitud debe ser positivo");
        }
    }

    public static SolicitudId de(long valor) {
        return new SolicitudId(valor);
    }

    public static SolicitudId de(Long valor) {
        return new SolicitudId(Objects.requireNonNull(valor, "El identificador es obligatorio"));
    }

    @Override
    public String toString() {
        return Long.toString(valor);
    }
}
