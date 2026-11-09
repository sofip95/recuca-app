package co.recuca.arranque.persistencia;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

/**
 * Consultas sobre las solicitudes de <b>actualización de datos</b>.
 *
 * <p>Todas filtran por {@code tipo} porque la tabla la comparten dos contextos
 * (DEC-037): sin el filtro, la bandeja del administrador mezclaría las de M02 con
 * las de carga de documento de M03, y CU-013 podría resolver una cuyo flujo no es
 * el suyo. El filtro está en las consultas y no en un {@code @Where} de la
 * entidad para que sea visible en cada una: una condición implícita se olvida
 * justo cuando alguien añade la consulta número cinco.</p>
 */
public interface SolicitudJpa extends JpaRepository<SolicitudHabilitacionEntidad, Long> {

    @Query("select s from SolicitudHabilitacionEntidad s "
         + "where s.id = :id and s.tipo = 'ACTUALIZACION_DE_DATOS'")
    Optional<SolicitudHabilitacionEntidad> deActualizacion(long id);

    @Query("select s from SolicitudHabilitacionEntidad s "
         + "where s.empleadoId = :empleadoId and s.tipo = 'ACTUALIZACION_DE_DATOS' "
         + "and s.estado in ('VIGENTE','PENDIENTE_DE_APROBACION') "
         + "order by s.creadaEn")
    List<SolicitudHabilitacionEntidad> enCursoDe(long empleadoId);

    @Query("select s from SolicitudHabilitacionEntidad s "
         + "where s.empleadoId = :empleadoId and s.tipo = 'ACTUALIZACION_DE_DATOS' "
         + "order by s.creadaEn desc")
    List<SolicitudHabilitacionEntidad> historialDe(long empleadoId);

    @Query("select s from SolicitudHabilitacionEntidad s "
         + "where s.tipo = 'ACTUALIZACION_DE_DATOS' "
         + "and s.estado = 'PENDIENTE_DE_APROBACION' "
         + "order by s.creadaEn")
    List<SolicitudHabilitacionEntidad> pendientesDeAprobacion();

    @Query("select s from SolicitudHabilitacionEntidad s "
         + "where s.tipo = 'ACTUALIZACION_DE_DATOS' "
         + "and s.estado = 'VIGENTE' "
         + "order by s.creadaEn")
    List<SolicitudHabilitacionEntidad> vigentes();
}
