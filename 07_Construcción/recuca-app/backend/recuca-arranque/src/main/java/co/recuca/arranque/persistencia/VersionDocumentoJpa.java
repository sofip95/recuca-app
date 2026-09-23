package co.recuca.arranque.persistencia;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface VersionDocumentoJpa extends JpaRepository<VersionDocumentoEntidad, Long> {

    Optional<VersionDocumentoEntidad> findByDocumentoEmpleadoIdAndVigenteTrue(Long documentoEmpleadoId);

    /** Todas las versiones de un documento, de la más reciente a la más antigua (CU-028). */
    List<VersionDocumentoEntidad> findByDocumentoEmpleadoIdOrderByNumeroDesc(Long documentoEmpleadoId);

    /**
     * Marca una versión como no vigente sin tocar ninguna otra columna:
     * {@code recuca_app} solo tiene {@code UPDATE} sobre {@code vigente}
     * en esta tabla (V12). Guardar la entidad completa violaría ese
     * privilegio en cuanto Hibernate intentara escribir cualquier otra
     * columna del historial no destructivo.
     */
    @Modifying
    @Query("update VersionDocumentoEntidad v set v.vigente = false where v.id = :id")
    int marcarNoVigente(@Param("id") long id);
}
