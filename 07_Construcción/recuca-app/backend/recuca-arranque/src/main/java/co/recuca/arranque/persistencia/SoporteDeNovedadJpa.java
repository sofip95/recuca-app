package co.recuca.arranque.persistencia;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface SoporteDeNovedadJpa extends JpaRepository<SoporteDeNovedadEntidad, Long> {

    Optional<SoporteDeNovedadEntidad> findByNovedadAusentismoIdAndVigenteTrue(Long novedadAusentismoId);

    List<SoporteDeNovedadEntidad> findByNovedadAusentismoIdOrderByNumeroDesc(Long novedadAusentismoId);

    @Modifying
    @Query("update SoporteDeNovedadEntidad s set s.vigente = false where s.novedadAusentismoId = :novedadId and s.vigente = true")
    void desmarcarVigente(@Param("novedadId") long novedadId);
}
