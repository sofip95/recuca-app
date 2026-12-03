package co.recuca.arranque.persistencia;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

/**
 * Consultas sobre las solicitudes de <b>carga de documento</b>.
 *
 * <p>Todas filtran por {@code tipo}, mismo motivo que {@code SolicitudJpa} de
 * M02: la tabla la comparten dos contextos (DEC-037).</p>
 */
public interface SolicitudCargaDocumentoJpa extends JpaRepository<SolicitudCargaDocumentoEntidad, Long> {

    @Query("select s from SolicitudCargaDocumentoEntidad s "
         + "where s.id = :id and s.tipo = 'CARGA_DE_DOCUMENTO'")
    Optional<SolicitudCargaDocumentoEntidad> deCarga(long id);

    @Query("select s from SolicitudCargaDocumentoEntidad s "
         + "where s.empleadoId = :empleadoId and s.tipo = 'CARGA_DE_DOCUMENTO' "
         + "and s.estado in ('VIGENTE','PENDIENTE_DE_APROBACION') "
         + "order by s.creadaEn")
    List<SolicitudCargaDocumentoEntidad> enCursoDe(long empleadoId);

    @Query("select s from SolicitudCargaDocumentoEntidad s "
         + "where s.empleadoId = :empleadoId and s.tipo = 'CARGA_DE_DOCUMENTO' "
         + "order by s.creadaEn desc")
    List<SolicitudCargaDocumentoEntidad> historialDe(long empleadoId);

    @Query("select s from SolicitudCargaDocumentoEntidad s "
         + "where s.tipo = 'CARGA_DE_DOCUMENTO' "
         + "and s.estado = 'PENDIENTE_DE_APROBACION' "
         + "order by s.creadaEn")
    List<SolicitudCargaDocumentoEntidad> pendientesDeAprobacion();

    @Query("select s from SolicitudCargaDocumentoEntidad s "
         + "where s.tipo = 'CARGA_DE_DOCUMENTO' "
         + "and s.estado = 'VIGENTE' "
         + "order by s.creadaEn")
    List<SolicitudCargaDocumentoEntidad> vigentes();
}
