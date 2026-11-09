package co.recuca.arranque.persistencia;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ContratoJpa extends JpaRepository<ContratoEntidad, Long> {

    /** El contrato vigente de este periodo laboral (CU-032, CU-038 precondición; INV-CON-02). */
    Optional<ContratoEntidad> findByPeriodoLaboralIdAndEstado(long periodoLaboralId, String estado);

    /** CU-033 · historial completo del empleado, de cualquier periodo, en orden cronológico. */
    List<ContratoEntidad> findByEmpleadoIdOrderByFechaInicio(long empleadoId);

    /** CU-037 paso 2 · candidatos a verificación. */
    @Query("select c from ContratoEntidad c where c.estado = 'VIGENTE' and c.tieneVencimiento = true")
    List<ContratoEntidad> vigentesConVencimiento();

    /** Ampliación de CU-037 · candidatos a la verificación del periodo de prueba. */
    @Query("select c from ContratoEntidad c where c.estado = 'VIGENTE' and c.tienePeriodoDePrueba = true")
    List<ContratoEntidad> vigentesConPeriodoDePrueba();
}
