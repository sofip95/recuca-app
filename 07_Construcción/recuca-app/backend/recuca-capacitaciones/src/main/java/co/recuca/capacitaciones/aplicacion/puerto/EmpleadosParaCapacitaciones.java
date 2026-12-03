package co.recuca.capacitaciones.aplicacion.puerto;

import co.recuca.capacitaciones.dominio.PublicoObjetivo;
import co.recuca.compartido.dominio.EmpleadoId;
import co.recuca.compartido.dominio.PeriodoLaboralId;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Lo que M09 necesita saber de los empleados (M02), por un puerto pequeño que
 * recuca-arranque implementa (Arquitectura.md §3, DEC-066): M09 no depende de
 * recuca-empleados.
 */
public interface EmpleadosParaCapacitaciones {

    record Empleado(EmpleadoId id, String nombreCompleto, String identificacion, String correo, String cargo,
                    String area, boolean activo) {}

    /**
     * CU-071 paso 6 y FA-03 · los empleados ACTIVOS que cumplen el criterio
     * hoy (RN-11), con su cargo y área actuales.
     */
    List<Empleado> activosSegun(PublicoObjetivo publico);

    /** Activos e inactivos, para mostrar nombres de convocados y asistentes de periodos anteriores. */
    Map<EmpleadoId, Empleado> porIds(Collection<EmpleadoId> ids);

    Optional<Empleado> porId(EmpleadoId id);

    /** Periodo laboral vigente (RN-13). Vacío si el empleado está retirado. */
    Optional<PeriodoLaboralId> periodoVigente(EmpleadoId id);

    /** Todos los activos con su periodo vigente: base de la inducción pendiente (CU-082). */
    List<EmpleadoActivoConPeriodo> activosConPeriodo();

    record EmpleadoActivoConPeriodo(Empleado empleado, PeriodoLaboralId periodo) {}
}
