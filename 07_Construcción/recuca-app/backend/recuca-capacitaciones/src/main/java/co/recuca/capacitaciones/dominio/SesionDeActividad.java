package co.recuca.capacitaciones.dominio;

import co.recuca.compartido.dominio.ReglaDeNegocioViolada;

import java.time.Instant;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneId;

/**
 * Sesión mensual de una actividad (CU-071 FA-01). Cada sesión tiene SU
 * PROPIO QR: un único código para todas permitiría confirmar asistencia a la
 * sesión equivocada (CU-073, INV-SES-A-01).
 *
 * <h2>Cuándo tiene QR</h2>
 *
 * <p>El QR se genera al fijar la fecha (CU-073 precondición: la ventana tiene
 * que estar definida), y solo si la ventana todavía no cerró: una sesión ya
 * realizada se documenta como histórico, sin QR ni notificaciones (CU-071
 * FE-03).</p>
 */
public record SesionDeActividad(Long id, long actividadId, int anio, int mes, LocalDate fecha,
                                VentanaDeValidez ventana, String codigoQr, boolean qrVigente,
                                EstadoDeSesion estado, String observaciones) {

    public SesionDeActividad {
        if (mes < 1 || mes > 12) {
            throw new ReglaDeNegocioViolada("MES_INVALIDO", "El mes programado debe estar entre 1 y 12.");
        }
        if (estado == null) estado = EstadoDeSesion.PROGRAMADA;
    }

    public static SesionDeActividad programada(long actividadId, int anio, int mes) {
        return new SesionDeActividad(null, actividadId, anio, mes, null, null, null, false,
                EstadoDeSesion.PROGRAMADA, null);
    }

    public YearMonth periodo() {
        return YearMonth.of(anio, mes);
    }

    public boolean tieneQrVigente() {
        return codigoQr != null && qrVigente;
    }

    /** CU-083 · cómo cuenta esta sesión frente al mes en curso. */
    public SituacionDeSesion situacionEn(YearMonth actual) {
        if (estado == EstadoDeSesion.CANCELADA) return SituacionDeSesion.CANCELADA;
        if (estado == EstadoDeSesion.EJECUTADA) return SituacionDeSesion.EJECUTADA;
        return periodo().isBefore(actual) ? SituacionDeSesion.VENCIDA_SIN_EJECUTAR : SituacionDeSesion.PENDIENTE;
    }

    /**
     * Fija la fecha concreta de la sesión y su ventana de validez. Si la
     * ventana todavía no cerró y la sesión no tiene QR, se genera
     * ({@code codigoNuevo}); si ya cerró, la sesión queda como histórico sin
     * QR (CU-071 FE-03). Cambiar la fecha conserva el QR que ya tenía:
     * la invalidación es solo por regeneración (CU-073 FA-01).
     */
    public SesionDeActividad conFecha(LocalDate nuevaFecha, VentanaHoraria horas, ZoneId zona, Instant ahora,
                                      java.util.function.Supplier<String> codigoNuevo) {
        exigirNoCancelada();
        if (nuevaFecha == null) {
            throw new ReglaDeNegocioViolada("FECHA_OBLIGATORIA", "Indique la fecha de la sesión.");
        }
        if (nuevaFecha.getYear() != anio || nuevaFecha.getMonthValue() != mes) {
            throw new ReglaDeNegocioViolada("FECHA_FUERA_DEL_MES",
                    "La fecha debe caer en el mes programado de la sesión (" + periodo() + ").");
        }
        VentanaDeValidez nueva = horas.en(nuevaFecha, zona);
        String codigo = codigoQr;
        boolean vigente = qrVigente;
        if (codigo == null && nueva.estadoEn(ahora) != EstadoDeVentana.CERRADA) {
            codigo = codigoNuevo.get();
            vigente = true;
        }
        return new SesionDeActividad(id, actividadId, anio, mes, nuevaFecha, nueva, codigo, vigente, estado,
                observaciones);
    }

    /**
     * CU-073 FA-01 · un código nuevo invalida el anterior. Las asistencias ya
     * registradas con él se conservan: no dependen del código, sino de la
     * sesión.
     */
    public SesionDeActividad conQrRegenerado(String codigoNuevo, Instant ahora) {
        exigirNoCancelada();
        if (ventana == null) {
            throw new ReglaDeNegocioViolada("SESION_SIN_FECHA",
                    "Fije primero la fecha de la sesión: el QR necesita su ventana de validez (CU-073).");
        }
        if (ventana.estadoEn(ahora) == EstadoDeVentana.CERRADA) {
            throw new ReglaDeNegocioViolada("VENTANA_CERRADA",
                    "La ventana de validez de la sesión ya cerró: un QR nuevo no serviría. Registre la asistencia "
                    + "manualmente (CU-079).");
        }
        return new SesionDeActividad(id, actividadId, anio, mes, fecha, ventana, codigoNuevo, true, estado,
                observaciones);
    }

    public SesionDeActividad ejecutada() {
        exigirNoCancelada();
        return new SesionDeActividad(id, actividadId, anio, mes, fecha, ventana, codigoQr, qrVigente,
                EstadoDeSesion.EJECUTADA, observaciones);
    }

    public SesionDeActividad conObservaciones(String texto) {
        exigirNoCancelada();
        String limpio = texto == null || texto.isBlank() ? null : texto.strip();
        if (limpio != null && limpio.length() > 1000) {
            throw new ReglaDeNegocioViolada("OBSERVACIONES_DEMASIADO_LARGAS",
                    "Las observaciones no pueden pasar de 1000 caracteres.");
        }
        return new SesionDeActividad(id, actividadId, anio, mes, fecha, ventana, codigoQr, qrVigente, estado, limpio);
    }

    /** CU-071 FA-02 · quitar el mes de una sesión no ejecutada. */
    public SesionDeActividad cancelada() {
        if (estado == EstadoDeSesion.EJECUTADA) {
            throw new ReglaDeNegocioViolada("SESION_EJECUTADA",
                    "La sesión de " + periodo() + " ya se ejecutó: conserva su fecha y sus asistencias (CU-071 FA-02).");
        }
        return new SesionDeActividad(id, actividadId, anio, mes, fecha, ventana, codigoQr, false,
                EstadoDeSesion.CANCELADA, observaciones);
    }

    /** Reactivar un mes que se había quitado y vuelve a programarse. */
    public SesionDeActividad reactivada() {
        return new SesionDeActividad(id, actividadId, anio, mes, null, null, null, false,
                EstadoDeSesion.PROGRAMADA, observaciones);
    }

    private void exigirNoCancelada() {
        if (estado == EstadoDeSesion.CANCELADA) {
            throw new ReglaDeNegocioViolada("SESION_CANCELADA",
                    "La sesión de " + periodo() + " se quitó al reprogramar la actividad.");
        }
    }
}
