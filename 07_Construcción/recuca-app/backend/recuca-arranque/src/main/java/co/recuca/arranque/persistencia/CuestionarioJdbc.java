package co.recuca.arranque.persistencia;

import co.recuca.capacitaciones.aplicacion.puerto.CuestionarioRepositorio;
import co.recuca.capacitaciones.dominio.Cuestionario;
import co.recuca.capacitaciones.dominio.Cuestionario.Opcion;
import co.recuca.capacitaciones.dominio.Cuestionario.Pregunta;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * M09 · {@code capacitaciones.cuestionario}, {@code pregunta_quiz} y
 * {@code opcion_pregunta} (CU-076, y el examen de inducción de CU-082).
 *
 * <p>Una versión vigente por dueño ({@code uq_cuestionario_vigente} y
 * {@code uq_cuestionario_vigente_induccion}): la anterior se desmarca ANTES de
 * insertar la nueva. Las preguntas y opciones de una versión no se modifican
 * nunca: modificarlas haría ininterpretable un resultado viejo.</p>
 */
@Repository
@Transactional
public class CuestionarioJdbc implements CuestionarioRepositorio {

    private final JdbcTemplate jdbc;

    public CuestionarioJdbc(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public Cuestionario guardarVersion(Cuestionario c) {
        retirarVigente(c.actividadId(), c.induccionId());
        Long id = jdbc.queryForObject("""
                INSERT INTO capacitaciones.cuestionario
                    (actividad_id, induccion_id, numero_version, puntaje_minimo, vigente, creado_en)
                VALUES (?, ?, ?, ?, true, ?) RETURNING id
                """, Long.class, c.actividadId(), c.induccionId(), c.numeroVersion(), c.puntajeMinimo(),
                Timestamp.from(c.creadoEn()));
        for (Pregunta p : c.preguntas()) {
            Long preguntaId = jdbc.queryForObject("""
                    INSERT INTO capacitaciones.pregunta_quiz (cuestionario_id, enunciado, orden) VALUES (?, ?, ?)
                    RETURNING id
                    """, Long.class, id, p.enunciado(), p.orden());
            for (Opcion o : p.opciones()) {
                jdbc.update("""
                        INSERT INTO capacitaciones.opcion_pregunta (pregunta_quiz_id, texto, es_correcta, orden)
                        VALUES (?, ?, ?, ?)
                        """, preguntaId, o.texto(), o.correcta(), o.orden());
            }
        }
        return porId(id).orElseThrow();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Cuestionario> porId(long id) {
        return jdbc.query("SELECT * FROM capacitaciones.cuestionario WHERE id = ?", this::fila, id)
                .stream().findFirst();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Cuestionario> vigenteDeActividad(long actividadId) {
        return jdbc.query("SELECT * FROM capacitaciones.cuestionario WHERE actividad_id = ? AND vigente",
                this::fila, actividadId).stream().findFirst();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Cuestionario> vigenteDeInduccion(long induccionId) {
        return jdbc.query("SELECT * FROM capacitaciones.cuestionario WHERE induccion_id = ? AND vigente",
                this::fila, induccionId).stream().findFirst();
    }

    @Override
    @Transactional(readOnly = true)
    public int ultimaVersionDeActividad(long actividadId) {
        Integer v = jdbc.queryForObject(
                "SELECT coalesce(max(numero_version), 0) FROM capacitaciones.cuestionario WHERE actividad_id = ?",
                Integer.class, actividadId);
        return v == null ? 0 : v;
    }

    @Override
    @Transactional(readOnly = true)
    public int ultimaVersionDeInduccion(long induccionId) {
        Integer v = jdbc.queryForObject(
                "SELECT coalesce(max(numero_version), 0) FROM capacitaciones.cuestionario WHERE induccion_id = ?",
                Integer.class, induccionId);
        return v == null ? 0 : v;
    }

    @Override
    public void retirarVigente(Long actividadId, Long induccionId) {
        if (actividadId != null) {
            jdbc.update("UPDATE capacitaciones.cuestionario SET vigente = false WHERE actividad_id = ? AND vigente",
                    actividadId);
        } else {
            jdbc.update("UPDATE capacitaciones.cuestionario SET vigente = false WHERE induccion_id = ? AND vigente",
                    induccionId);
        }
    }

    private Cuestionario fila(ResultSet rs, int i) throws SQLException {
        long id = rs.getLong("id");
        long actividad = rs.getLong("actividad_id");
        boolean sinActividad = rs.wasNull();
        long induccion = rs.getLong("induccion_id");
        boolean sinInduccion = rs.wasNull();
        List<Pregunta> preguntas = new ArrayList<>();
        for (var p : jdbc.queryForList("""
                SELECT id, enunciado, orden FROM capacitaciones.pregunta_quiz WHERE cuestionario_id = ? ORDER BY orden
                """, id)) {
            long preguntaId = ((Number) p.get("id")).longValue();
            List<Opcion> opciones = jdbc.query("""
                    SELECT id, texto, es_correcta, orden FROM capacitaciones.opcion_pregunta
                     WHERE pregunta_quiz_id = ? ORDER BY orden
                    """, (r, n) -> new Opcion(r.getLong("id"), r.getString("texto"), r.getBoolean("es_correcta"),
                    r.getInt("orden")), preguntaId);
            preguntas.add(new Pregunta(preguntaId, (String) p.get("enunciado"), ((Number) p.get("orden")).intValue(),
                    opciones));
        }
        return new Cuestionario(id, sinActividad ? null : actividad, sinInduccion ? null : induccion,
                rs.getInt("numero_version"), rs.getBigDecimal("puntaje_minimo"), rs.getBoolean("vigente"),
                rs.getTimestamp("creado_en").toInstant(), preguntas);
    }
}
