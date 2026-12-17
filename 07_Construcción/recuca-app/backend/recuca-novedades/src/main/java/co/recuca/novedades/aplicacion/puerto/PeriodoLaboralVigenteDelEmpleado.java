package co.recuca.novedades.aplicacion.puerto;

import co.recuca.compartido.dominio.EmpleadoId;
import co.recuca.compartido.dominio.PeriodoLaboralId;

import java.time.LocalDate;
import java.util.Optional;

/**
 * El periodo laboral vigente del empleado, duplicado del homónimo de M03/M04
 * (Arquitectura.md §3, precedente DEC-066): CU-040/044/045 exigen empleado
 * activo (RN-11) y toda novedad pertenece a un periodo laboral (criterio C7).
 */
public interface PeriodoLaboralVigenteDelEmpleado {

    Optional<PeriodoLaboralId> de(EmpleadoId empleadoId);

    /** Día en que empezó el vínculo vigente (DEC-214): una ausencia anterior se advierte. */
    Optional<LocalDate> inicioDe(EmpleadoId empleadoId);
}
