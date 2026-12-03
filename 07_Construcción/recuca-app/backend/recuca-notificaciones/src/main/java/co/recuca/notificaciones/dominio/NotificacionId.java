package co.recuca.notificaciones.dominio;

import java.util.Objects;

/** Identificador técnico de una notificación (CU-119). */
public record NotificacionId(long valor) {

    public NotificacionId {
        if (valor <= 0) {
            throw new IllegalArgumentException("El identificador de notificación debe ser positivo");
        }
    }

    public static NotificacionId de(long valor) {
        return new NotificacionId(valor);
    }

    public static NotificacionId de(Long valor) {
        return new NotificacionId(Objects.requireNonNull(valor, "El identificador es obligatorio"));
    }

    @Override
    public String toString() {
        return Long.toString(valor);
    }
}
