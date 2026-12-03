package co.recuca.arranque.persistencia;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface DocumentoEmpleadoJpa extends JpaRepository<DocumentoEmpleadoEntidad, Long> {

    /**
     * El documento vigente de ese tipo, dentro de ESTE periodo laboral —no del
     * empleado en general—: es exactamente el alcance de
     * {@code uq_documento_tipo_vigente} (periodo_laboral_id, tipo_documento_id).
     * Tras un reingreso (RN-13), el periodo nuevo empieza sin documentos, aunque
     * el periodo anterior conserve los suyos con estado VIGENTE.
     */
    @Query("select d from DocumentoEmpleadoEntidad d "
         + "where d.periodoLaboralId = :periodoLaboralId and d.tipoDocumentoId = :tipoDocumentoId "
         + "and d.estado = 'VIGENTE'")
    Optional<DocumentoEmpleadoEntidad> vigenteDe(@Param("periodoLaboralId") long periodoLaboralId,
                                                  @Param("tipoDocumentoId") long tipoDocumentoId);

    /** Todos los documentos del periodo, vigentes y retirados (CU-026 a CU-029). */
    List<DocumentoEmpleadoEntidad> findByPeriodoLaboralIdOrderByNombre(long periodoLaboralId);

    /** CU-030 paso 2 · candidatos a verificación, de cualquier empleado y periodo. */
    List<DocumentoEmpleadoEntidad> findByEstadoAndTieneVencimientoTrue(String estado);
}
