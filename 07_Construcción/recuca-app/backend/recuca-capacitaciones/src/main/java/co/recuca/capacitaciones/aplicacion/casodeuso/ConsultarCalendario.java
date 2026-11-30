package co.recuca.capacitaciones.aplicacion.casodeuso;

import co.recuca.capacitaciones.aplicacion.puerto.ActividadRepositorio;
import co.recuca.capacitaciones.aplicacion.puerto.CuestionarioRepositorio;
import co.recuca.capacitaciones.aplicacion.puerto.EmpleadosParaCapacitaciones;
import co.recuca.capacitaciones.aplicacion.puerto.EmpleadosParaCapacitaciones.Empleado;
import co.recuca.capacitaciones.aplicacion.puerto.SesionRepositorio;
import co.recuca.capacitaciones.dominio.Actividad;
import co.recuca.capacitaciones.dominio.Cuestionario;
import co.recuca.capacitaciones.dominio.SesionDeActividad;
import co.recuca.capacitaciones.dominio.TipoDePlan;
import co.recuca.compartido.dominio.RecursoNoEncontrado;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * CU-072 · Consultar el calendario de actividades de un plan (RF-CAP-02).
 * Los dos planes se consultan por separado (criterio 1) y los años
 * anteriores siguen consultables (criterio 3, RN-19). Nada se modifica.
 *
 * <p>FA-02 (exportar) no se construye: invocaba CU-118-A, que no se construye
 * (DEC-204).</p>
 */
public class ConsultarCalendario {

    private final ActividadRepositorio actividades;
    private final SesionRepositorio sesiones;
    private final CuestionarioRepositorio cuestionarios;
    private final EmpleadosParaCapacitaciones empleados;

    public ConsultarCalendario(ActividadRepositorio actividades, SesionRepositorio sesiones,
                               CuestionarioRepositorio cuestionarios, EmpleadosParaCapacitaciones empleados) {
        this.actividades = actividades;
        this.sesiones = sesiones;
        this.cuestionarios = cuestionarios;
        this.empleados = empleados;
    }

    public record ActividadDelCalendario(Actividad actividad, List<SesionDeActividad> sesiones) {}

    public record DetalleDeActividad(Actividad actividad, List<SesionDeActividad> sesiones,
                                     List<Empleado> destinatarios, Optional<Cuestionario> cuestionario) {}

    /** Pasos 1 y 2, FA-01, FE-01 (vacío: la pantalla invita a programar). */
    public List<ActividadDelCalendario> delPlan(TipoDePlan plan, int anio) {
        Map<Long, List<SesionDeActividad>> porActividad = sesiones.delPlan(plan, anio).stream()
                .collect(Collectors.groupingBy(SesionDeActividad::actividadId));
        return actividades.delPlan(plan, anio).stream()
                .sorted(Comparator.comparing(Actividad::nombre, String.CASE_INSENSITIVE_ORDER))
                .map(a -> new ActividadDelCalendario(a, porActividad.getOrDefault(a.id(), List.of()).stream()
                        .sorted(Comparator.comparingInt(SesionDeActividad::mes)).toList()))
                .toList();
    }

    /** Paso 3 · la actividad con sus sesiones, destinatarios y cuestionario. */
    public DetalleDeActividad detalle(long actividadId) {
        Actividad actividad = actividades.porId(actividadId)
                .orElseThrow(() -> new RecursoNoEncontrado("La actividad no existe."));
        List<Empleado> destinatarios = empleados.porIds(actividades.destinatarios(actividadId)).values().stream()
                .sorted(Comparator.comparing(Empleado::nombreCompleto, String.CASE_INSENSITIVE_ORDER)).toList();
        return new DetalleDeActividad(actividad,
                sesiones.deActividad(actividadId).stream()
                        .sorted(Comparator.comparingInt(SesionDeActividad::mes)).toList(),
                destinatarios, cuestionarios.vigenteDeActividad(actividadId));
    }
}
