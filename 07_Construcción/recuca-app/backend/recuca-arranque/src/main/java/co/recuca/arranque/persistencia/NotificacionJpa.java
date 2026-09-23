package co.recuca.arranque.persistencia;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;

public interface NotificacionJpa extends JpaRepository<NotificacionEntidad, Long> {

    /** CU-120 paso 2, FA-01 (filtro opcional por tipo y por estado), {@code ix_notificacion_bandeja}. */
    @Query("select n from NotificacionEntidad n where n.destinatarioCuentaId = :cuentaId "
         + "and (:tipo is null or n.tipo = :tipo) and (:estado is null or n.estado = :estado) "
         + "order by case when n.estado = 'NO_LEIDA' then 0 else 1 end, n.emitidaEn desc")
    List<NotificacionEntidad> bandejaDe(@Param("cuentaId") Long cuentaId, @Param("tipo") String tipo,
                                        @Param("estado") String estado);

    long countByDestinatarioCuentaIdAndEstado(Long destinatarioCuentaId, String estado);

    @Modifying
    @Query("update NotificacionEntidad n set n.estado = 'LEIDA', n.leidaEn = :ahora "
         + "where n.id in :ids and n.destinatarioCuentaId = :cuentaId and n.estado = 'NO_LEIDA'")
    int marcarComoLeidas(@Param("ids") List<Long> ids, @Param("cuentaId") Long cuentaId, @Param("ahora") Instant ahora);
}
