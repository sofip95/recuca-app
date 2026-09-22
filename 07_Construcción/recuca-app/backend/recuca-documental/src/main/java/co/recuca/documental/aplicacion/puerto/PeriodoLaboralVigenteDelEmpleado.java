package co.recuca.documental.aplicacion.puerto;

import co.recuca.compartido.dominio.EmpleadoId;
import co.recuca.compartido.dominio.PeriodoLaboralId;

import java.util.Optional;

/**
 * El periodo laboral vigente del empleado, visto desde M03 (CU-021 precondición,
 * FE-03, RN-13). Puerto diminuto entre contextos, mismo principio que DEC-066.
 *
 * <p>Un solo método, un solo dato: vacío significa «este empleado no tiene hoy
 * un periodo laboral vigente» —porque no existe o porque está retirado—, que es
 * exactamente la comprobación que CU-021 FE-03 necesita («el sistema no admite
 * cargas en la ficha de un empleado retirado»). No hace falta un campo
 * {@code activo} aparte: un periodo cerrado ya responde esa pregunta.</p>
 */
public interface PeriodoLaboralVigenteDelEmpleado {

    Optional<PeriodoLaboralId> de(EmpleadoId empleadoId);
}
