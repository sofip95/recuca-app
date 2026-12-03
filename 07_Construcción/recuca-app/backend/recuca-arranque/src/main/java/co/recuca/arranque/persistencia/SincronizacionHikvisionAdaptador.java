package co.recuca.arranque.persistencia;

import co.recuca.asistencia.aplicacion.puerto.SincronizacionRepositorio;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.Optional;

/** CU-057 · bitácora operativa de {@code asistencia.sincronizacion_hikvision}. */
@Repository
@Transactional
public class SincronizacionHikvisionAdaptador implements SincronizacionRepositorio {

    private final JdbcTemplate jdbc;

    public SincronizacionHikvisionAdaptador(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Instant> marcaUltimaExitosa() {
        // No se filtra por resultado = 'EXITOSA': finalizar() también guarda
        // marca_ultima_exitosa en una corrida PARCIAL o FALLIDA, justo para
        // no perder el avance de páginas ya procesadas antes del error
        // (ver su propio javadoc). Filtrar por EXITOSA aquí (hallazgo de
        // revisión) ignoraba ese avance y obligaba a repetir páginas ya
        // incorporadas en cada corrida siguiente.
        return jdbc.query("""
                SELECT marca_ultima_exitosa FROM asistencia.sincronizacion_hikvision
                 WHERE marca_ultima_exitosa IS NOT NULL
                 ORDER BY finalizada_en DESC LIMIT 1
                """, (rs, i) -> rs.getTimestamp("marca_ultima_exitosa").toInstant())
                .stream().findFirst();
    }

    @Override
    public long iniciar(boolean disparoManual) {
        return jdbc.queryForObject("""
                INSERT INTO asistencia.sincronizacion_hikvision (disparo_manual) VALUES (?)
                RETURNING id
                """, Long.class, disparoManual);
    }

    @Override
    public void finalizar(long id, String resultado, int eventosRecibidos, int incorporados, int descartados,
                          int noResueltos, String detalleFallo, Instant nuevaMarca) {
        jdbc.update("""
                UPDATE asistencia.sincronizacion_hikvision
                   SET finalizada_en = now(), resultado = ?, eventos_recibidos = ?, incorporados = ?,
                       descartados = ?, no_resueltos = ?, detalle_fallo = ?,
                       marca_ultima_exitosa = COALESCE(?, marca_ultima_exitosa)
                 WHERE id = ?
                """, resultado, eventosRecibidos, incorporados, descartados, noResueltos, detalleFallo,
                nuevaMarca != null ? Timestamp.from(nuevaMarca) : null, id);
    }
}
