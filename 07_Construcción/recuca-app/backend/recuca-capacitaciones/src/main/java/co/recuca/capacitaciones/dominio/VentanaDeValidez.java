package co.recuca.capacitaciones.dominio;

import co.recuca.compartido.dominio.ReglaDeNegocioViolada;

import java.time.Instant;

/**
 * Ventana de validez del registro de asistencia por QR de una sesión
 * (RF-CAP-10, INV-ACT-04). Fuera de ella solo el administrador registra
 * asistencia: la restricción aplica al empleado (CU-079 FA-02).
 */
public record VentanaDeValidez(Instant inicio, Instant fin) {

    public VentanaDeValidez {
        if (inicio == null || fin == null) {
            throw new ReglaDeNegocioViolada("VENTANA_INCOMPLETA", "La ventana de validez necesita inicio y fin.");
        }
        if (!fin.isAfter(inicio)) {
            throw new ReglaDeNegocioViolada("VENTANA_INCOHERENTE",
                    "La ventana de validez termina antes de comenzar (CU-071 FE-02).");
        }
    }

    public EstadoDeVentana estadoEn(Instant instante) {
        if (instante.isBefore(inicio)) return EstadoDeVentana.NO_INICIADA;
        if (instante.isAfter(fin)) return EstadoDeVentana.CERRADA;
        return EstadoDeVentana.VIGENTE;
    }
}
