package co.recuca.documental.aplicacion.puerto;

import co.recuca.compartido.dominio.EmpleadoId;
import co.recuca.compartido.dominio.PeriodoLaboralId;

import java.util.Optional;

/**
 * El último vínculo cerrado de un empleado retirado, visto desde M03
 * (CU-017 FA-01, DEC-207). Puerto diminuto entre contextos, mismo principio
 * que {@link PeriodoLaboralVigenteDelEmpleado} (DEC-066).
 *
 * <p>Vacío significa «este empleado no está retirado» —o no existe—: un
 * empleado activo carga en su vínculo vigente, nunca en uno cerrado. Con un
 * retirado, es el vínculo que cerró su retiro, el único que admite la carta y
 * la liquidación que CU-017 FA-01 deja «para cargar después». Los vínculos
 * cerrados más antiguos no reciben nada (RN-13).</p>
 */
public interface VinculoCerradoDelRetirado {

    /** Nombre propio y no {@code de}: el mismo adaptador implementa también el puerto del vínculo vigente. */
    Optional<PeriodoLaboralId> vinculoQueCerroElRetiro(EmpleadoId empleadoId);
}
