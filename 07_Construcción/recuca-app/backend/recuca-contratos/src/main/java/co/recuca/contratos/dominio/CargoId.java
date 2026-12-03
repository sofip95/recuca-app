package co.recuca.contratos.dominio;

import java.util.Objects;

/**
 * Identificador del cargo desempeñado bajo el contrato (RF-CON-05, CU-131).
 *
 * <p>Duplicado a propósito del homónimo de {@code co.recuca.empleados.dominio}:
 * si este módulo lo importara desde allí, dependería de M02 y la frontera
 * entre contextos dejaría de existir (Arquitectura.md §3, mismo criterio que
 * {@code ActorDeLaOperacion} y otros tipos pequeños duplicados en M03).</p>
 */
public record CargoId(long valor) {

    public CargoId {
        if (valor <= 0) {
            throw new IllegalArgumentException("El identificador de cargo debe ser positivo");
        }
    }

    public static CargoId de(long valor) {
        return new CargoId(valor);
    }

    public static CargoId de(Long valor) {
        return new CargoId(Objects.requireNonNull(valor, "El identificador es obligatorio"));
    }

    @Override
    public String toString() {
        return Long.toString(valor);
    }
}
