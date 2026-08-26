package co.recuca.arranque.persistencia;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface TokenRecuperacionJpa extends JpaRepository<TokenRecuperacionEntidad, Long> {

    Optional<TokenRecuperacionEntidad> findByTokenHash(String tokenHash);

    // Se marcan usados en lugar de borrarlos: RN-19 y, sobre todo, porque un
    // token emitido es un hecho auditable —alguien pidió recuperar esa cuenta—
    // y borrarlo eliminaría el rastro de un posible intento de toma de cuenta.
    @Modifying
    @Query("update TokenRecuperacionEntidad t set t.usado = true "
         + "where t.cuentaAccesoId = :cuentaId and t.usado = false")
    int invalidarLosDeLaCuenta(@Param("cuentaId") Long cuentaId);
}
