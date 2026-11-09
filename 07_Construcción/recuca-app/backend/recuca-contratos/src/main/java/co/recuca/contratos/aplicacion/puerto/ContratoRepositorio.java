package co.recuca.contratos.aplicacion.puerto;

import co.recuca.compartido.dominio.EmpleadoId;
import co.recuca.compartido.dominio.PeriodoLaboralId;
import co.recuca.contratos.dominio.Contrato;
import co.recuca.contratos.dominio.ContratoId;

import java.util.List;
import java.util.Optional;

/**
 * Persistencia de los contratos (CU-031 a CU-033, CU-037, CU-038).
 *
 * <p><b>No hay operación de borrado.</b> RN-03/RN-19: renovar y terminar son
 * cambios de estado que pasan por {@link #guardar}, nunca una eliminación.
 * No hace falta traslape explícito en este puerto: {@code
 * ex_contrato_sin_traslape} lo garantiza la base (CU-031 FE-01), y el
 * manejador de errores lo traduce a un mensaje entendible.</p>
 */
public interface ContratoRepositorio {

    /** Inserta el contrato si es nuevo, o actualiza el existente (renovación, terminación). */
    Contrato guardar(Contrato contrato);

    Optional<Contrato> porId(ContratoId id);

    /** El contrato vigente de este periodo laboral, si lo hay (CU-032, CU-038 precondición). */
    Optional<Contrato> vigenteDe(PeriodoLaboralId periodoLaboralId);

    /** CU-033 · todos los contratos del empleado, de cualquier periodo, en orden cronológico. */
    List<Contrato> porEmpleado(EmpleadoId empleadoId);

    /** CU-037 paso 2 · candidatos a verificación: vigentes con fecha de terminación, de cualquier empleado. */
    List<Contrato> vigentesConVencimiento();

    /**
     * Ampliación de CU-037 · candidatos a la verificación del periodo de
     * prueba: vigentes con periodo de prueba, de cualquier empleado.
     */
    List<Contrato> vigentesConPeriodoDePrueba();
}
