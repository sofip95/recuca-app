package co.recuca.arranque.persistencia;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Optional;

public interface SesionJpa extends JpaRepository<SesionEntidad, Long> {

    Optional<SesionEntidad> findByTokenHash(String tokenHash);

    @Modifying
    @Query("delete from SesionEntidad s where s.tokenHash = :tokenHash")
    int borrarPorTokenHash(@Param("tokenHash") String tokenHash);

    @Modifying
    @Query("delete from SesionEntidad s where s.cuentaAccesoId = :cuentaId")
    int borrarTodasDeLaCuenta(@Param("cuentaId") Long cuentaId);

    @Modifying
    @Query("delete from SesionEntidad s where s.expiraEn < :corte")
    int borrarExpiradas(@Param("corte") Instant corte);
}
