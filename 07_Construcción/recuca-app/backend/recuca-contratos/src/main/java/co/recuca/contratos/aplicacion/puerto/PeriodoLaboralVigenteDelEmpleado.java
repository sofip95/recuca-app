package co.recuca.contratos.aplicacion.puerto;

import co.recuca.compartido.dominio.EmpleadoId;
import co.recuca.compartido.dominio.PeriodoLaboralId;

import java.util.Optional;

/**
 * El periodo laboral vigente del empleado, visto desde M04 (CU-031 FE-03,
 * RN-11, RN-13). Puerto diminuto entre contextos (DEC-066), duplicado del
 * homónimo de {@code co.recuca.documental.aplicacion.puerto} por la misma
 * razón que ese: cada módulo consumidor declara el suyo.
 *
 * <p>Vacío significa «este empleado no tiene hoy un periodo laboral
 * vigente» —porque no existe o porque está retirado—.</p>
 */
public interface PeriodoLaboralVigenteDelEmpleado {

    Optional<PeriodoLaboralId> de(EmpleadoId empleadoId);
}
