package co.recuca.capacitaciones.dominio;

import co.recuca.compartido.dominio.ReglaDeNegocioViolada;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;

/**
 * Horas de apertura y cierre de la ventana de validez del QR, comunes a las
 * sesiones de una actividad (CU-071 paso 3, RF-CAP-10).
 *
 * <p>Se pide al programar porque CU-071 la exige ahí, cuando la fecha
 * concreta de cada sesión todavía puede no saberse: se programa por mes. Al
 * fijar la fecha de una sesión, estas horas se convierten en una
 * {@link VentanaDeValidez} con instantes reales.</p>
 */
public record VentanaHoraria(LocalTime inicio, LocalTime fin) {

    public VentanaHoraria {
        if (inicio == null || fin == null) {
            throw new ReglaDeNegocioViolada("VENTANA_INCOMPLETA",
                    "Indique la hora de inicio y la de fin de la ventana de validez del QR.");
        }
        // CU-071 FE-02 · ventana incoherente.
        if (!fin.isAfter(inicio)) {
            throw new ReglaDeNegocioViolada("VENTANA_INCOHERENTE",
                    "La ventana de validez termina antes de comenzar: la hora de fin debe ser posterior a la de inicio.");
        }
    }

    /** La ventana concreta de una sesión que ocurre en {@code fecha}, en la zona del negocio. */
    public VentanaDeValidez en(LocalDate fecha, ZoneId zona) {
        return new VentanaDeValidez(fecha.atTime(inicio).atZone(zona).toInstant(),
                fecha.atTime(fin).atZone(zona).toInstant());
    }
}
