package co.recuca.seguridad.dominio;

import java.time.Duration;
import java.time.Instant;
import java.util.Objects;

/**
 * Ventana de validez de la credencial inicial (RF-USR-13, RN-20).
 *
 * <p>La credencial inicial es el número de cédula del empleado y caduca a los
 * treinta días calendario. Mientras esté vigente, la sesión es restringida: solo
 * se admite el cambio de contraseña. Vencida, únicamente el administrador
 * restablece el acceso (RF-USR-07).</p>
 *
 * <p>Se modela como objeto de valor con las dos marcas juntas porque la base las
 * ata con {@code ck_cuenta_credencial}: o están las dos o no está ninguna.
 * Separarlas en dos campos sueltos permitiría construir en memoria un estado que
 * la base rechaza al guardar, y el error aparecería al hacer flush, lejos de
 * donde se cometió.</p>
 */
public record CredencialInicial(Instant emitidaEn, Instant caducaEl) {

    public static final Duration VIGENCIA = Duration.ofDays(30);

    public CredencialInicial {
        Objects.requireNonNull(emitidaEn, "La fecha de emisión es obligatoria");
        Objects.requireNonNull(caducaEl, "La fecha de caducidad es obligatoria");
        if (!caducaEl.isAfter(emitidaEn)) {
            throw new IllegalArgumentException("La caducidad debe ser posterior a la emisión");
        }
    }

    public static CredencialInicial emitidaEn(Instant instante) {
        return new CredencialInicial(instante, instante.plus(VIGENCIA));
    }

    public boolean caducadaA(Instant instante) {
        return !instante.isBefore(caducaEl);
    }
}
