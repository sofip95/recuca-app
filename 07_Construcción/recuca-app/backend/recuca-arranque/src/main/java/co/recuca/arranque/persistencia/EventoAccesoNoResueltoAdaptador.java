package co.recuca.arranque.persistencia;

import co.recuca.asistencia.aplicacion.puerto.EventoAccesoNoResueltoRepositorio;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;

/** CU-057 FA-03 · {@code asistencia.evento_acceso_no_resuelto}. */
@Repository
@Transactional
public class EventoAccesoNoResueltoAdaptador implements EventoAccesoNoResueltoRepositorio {

    private final JdbcTemplate jdbc;

    public EventoAccesoNoResueltoAdaptador(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    @Transactional(readOnly = true)
    public boolean existeEvento(String idEventoExterno) {
        Boolean existe = jdbc.queryForObject("""
                SELECT EXISTS (SELECT 1 FROM asistencia.evento_acceso_no_resuelto WHERE id_evento_externo = ?)
                """, Boolean.class, idEventoExterno);
        return Boolean.TRUE.equals(existe);
    }

    @Override
    public void conservar(String identificadorDispositivo, Instant ocurridoEn, String idEventoExterno,
                          String cargaOriginalJson) {
        jdbc.update("""
                INSERT INTO asistencia.evento_acceso_no_resuelto
                    (identificador_dispositivo, ocurrido_en, id_evento_externo, carga_original)
                VALUES (?, ?, ?, ?::jsonb)
                """, identificadorDispositivo, Timestamp.from(ocurridoEn), idEventoExterno, cargaOriginalJson);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ResumenIdentificador> listarIdentificadoresPendientes() {
        return jdbc.query("""
                SELECT identificador_dispositivo, COUNT(*) AS cantidad, MAX(ocurrido_en) AS mas_reciente
                  FROM asistencia.evento_acceso_no_resuelto
                 WHERE estado = 'NO_RESUELTO'
                 GROUP BY identificador_dispositivo
                 ORDER BY mas_reciente DESC
                """, (rs, i) -> new ResumenIdentificador(rs.getString("identificador_dispositivo"),
                        rs.getLong("cantidad"), rs.getTimestamp("mas_reciente").toInstant()));
    }

    @Override
    @Transactional(readOnly = true)
    public List<EventoPendiente> listarPorIdentificador(String identificadorDispositivo) {
        return jdbc.query("""
                SELECT id, ocurrido_en, id_evento_externo, (carga_original ->> 'direction')::int AS direccion
                  FROM asistencia.evento_acceso_no_resuelto
                 WHERE identificador_dispositivo = ? AND estado = 'NO_RESUELTO'
                 ORDER BY ocurrido_en
                """, (rs, i) -> {
                    Object direccion = rs.getObject("direccion");
                    return new EventoPendiente(rs.getLong("id"), rs.getTimestamp("ocurrido_en").toInstant(),
                            rs.getString("id_evento_externo"), direccion == null ? null : ((Number) direccion).intValue());
                }, identificadorDispositivo);
    }

    @Override
    public void marcarIncorporado(long eventoId, long marcacionId) {
        jdbc.update("""
                UPDATE asistencia.evento_acceso_no_resuelto SET estado = 'INCORPORADO', marcacion_id = ?
                 WHERE id = ?
                """, marcacionId, eventoId);
    }
}
