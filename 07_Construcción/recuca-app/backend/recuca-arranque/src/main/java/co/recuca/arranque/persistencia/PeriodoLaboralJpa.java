package co.recuca.arranque.persistencia;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface PeriodoLaboralJpa extends JpaRepository<PeriodoLaboralEntidad, Long> {

    /**
     * El vínculo vigente. A lo sumo hay uno: lo garantiza el índice único parcial
     * {@code uq_periodo_uno_vigente} (INV-PER-01), no esta consulta.
     */
    @Query("select p from PeriodoLaboralEntidad p "
         + "where p.empleadoId = :empleadoId and p.estado = 'VIGENTE'")
    Optional<PeriodoLaboralEntidad> vigenteDe(long empleadoId);

    @Query("select p from PeriodoLaboralEntidad p "
         + "where p.empleadoId = :empleadoId order by p.numeroVinculo")
    List<PeriodoLaboralEntidad> deEmpleado(long empleadoId);
}
