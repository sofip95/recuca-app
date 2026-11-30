package co.recuca.capacitaciones.dominio;

import co.recuca.compartido.dominio.ReglaDeNegocioViolada;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

/**
 * Actividad o capacitación de un plan anual (CU-071, RF-CAP-01). Los dos
 * planes comparten toda la mecánica (RF-SST-02): el Plan de Trabajo Anual del
 * SG-SST es esta misma actividad con {@link TipoDePlan#SST}.
 *
 * <p>El estado es un resumen del de sus sesiones ({@link #derivarEstado}): se
 * guarda para poder filtrar el calendario sin recalcular, y se recalcula cada
 * vez que una sesión cambia y en la verificación diaria.</p>
 */
public record Actividad(Long id, String nombre, String descripcion, TipoDePlan plan, int anio,
                        PublicoObjetivo publico, VentanaHoraria ventana, EstadoDeActividad estado,
                        Instant creadaEn) {

    public Actividad {
        if (nombre == null || nombre.isBlank()) {
            throw new ReglaDeNegocioViolada("ACTIVIDAD_INCOMPLETA", "El nombre de la actividad es obligatorio.");
        }
        nombre = nombre.strip();
        if (nombre.length() > 200) {
            throw new ReglaDeNegocioViolada("ACTIVIDAD_INCOMPLETA", "El nombre no puede pasar de 200 caracteres.");
        }
        descripcion = descripcion == null || descripcion.isBlank() ? null : descripcion.strip();
        if (descripcion != null && descripcion.length() > 1000) {
            throw new ReglaDeNegocioViolada("ACTIVIDAD_INCOMPLETA", "La descripción no puede pasar de 1000 caracteres.");
        }
        if (plan == null) {
            throw new ReglaDeNegocioViolada("ACTIVIDAD_INCOMPLETA", "Indique el plan: SST o Talento Humano.");
        }
        if (anio < 2000 || anio > 2200) {
            throw new ReglaDeNegocioViolada("ACTIVIDAD_INCOMPLETA", "El año del plan no es válido.");
        }
        if (publico == null) {
            throw new ReglaDeNegocioViolada("PUBLICO_INCOMPLETO", "Indique el público objetivo de la actividad.");
        }
        if (ventana == null) {
            throw new ReglaDeNegocioViolada("VENTANA_INCOMPLETA",
                    "Indique la ventana de validez del registro de asistencia por QR (RF-CAP-10).");
        }
        if (estado == null) estado = EstadoDeActividad.PROGRAMADA;
    }

    public static Actividad programar(String nombre, String descripcion, TipoDePlan plan, int anio,
                                      PublicoObjetivo publico, VentanaHoraria ventana, Instant ahora) {
        return new Actividad(null, nombre, descripcion, plan, anio, publico, ventana, EstadoDeActividad.PROGRAMADA,
                ahora);
    }

    public Optional<Long> idOpcional() {
        return Optional.ofNullable(id);
    }

    public Actividad conId(long nuevoId) {
        return new Actividad(nuevoId, nombre, descripcion, plan, anio, publico, ventana, estado, creadaEn);
    }

    public Actividad conEstado(EstadoDeActividad nuevo) {
        return new Actividad(id, nombre, descripcion, plan, anio, publico, ventana, nuevo, creadaEn);
    }

    /**
     * Resumen de las sesiones (CU-072 paso 2): ejecutada si todas las no
     * canceladas lo están; vencida sin ejecutar si alguna quedó atrás sin
     * ejecutarse (CU-083 criterio 4); programada en otro caso.
     */
    public static EstadoDeActividad derivarEstado(List<SesionDeActividad> sesiones, java.time.YearMonth actual) {
        List<SesionDeActividad> vigentes = sesiones.stream()
                .filter(s -> s.estado() != EstadoDeSesion.CANCELADA).toList();
        if (vigentes.isEmpty()) return EstadoDeActividad.PROGRAMADA;
        if (vigentes.stream().allMatch(s -> s.estado() == EstadoDeSesion.EJECUTADA)) {
            return EstadoDeActividad.EJECUTADA;
        }
        if (vigentes.stream().anyMatch(s -> s.situacionEn(actual) == SituacionDeSesion.VENCIDA_SIN_EJECUTAR)) {
            return EstadoDeActividad.VENCIDA_SIN_EJECUTAR;
        }
        return EstadoDeActividad.PROGRAMADA;
    }
}
