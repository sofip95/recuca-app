package co.recuca.arranque.persistencia;

import co.recuca.capacitaciones.aplicacion.puerto.AsistenciaRepositorio;
import co.recuca.capacitaciones.dominio.Asistencia;
import co.recuca.capacitaciones.dominio.OrigenDeAsistencia;
import co.recuca.compartido.dominio.CuentaAccesoId;
import co.recuca.compartido.dominio.EmpleadoId;
import co.recuca.compartido.dominio.PeriodoLaboralId;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * M09 · {@code capacitaciones.asistencia_actividad} y {@code respuesta_quiz}
 * (CU-075, CU-077, CU-079). El resultado del quiz se escribe una sola vez: la
 * sentencia exige que aún no exista ({@code respondido_en IS NULL}), y si otra
 * petición se adelantó no toca nada (RN-19).
 */
@Repository
@Transactional
public class AsistenciaJdbc implements AsistenciaRepositorio {

    private final JdbcTemplate jdbc;

    public AsistenciaJdbc(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Asistencia> deEmpleadoEnSesion(long sesionId, EmpleadoId empleado) {
        return jdbc.query("""
                SELECT * FROM capacitaciones.asistencia_actividad WHERE sesion_actividad_id = ? AND empleado_id = ?
                """, this::fila, sesionId, empleado.valor()).stream().findFirst();
    }

    @Override
    public Asistencia registrar(Asistencia a) {
        Long id = jdbc.queryForObject("""
                INSERT INTO capacitaciones.asistencia_actividad
                    (sesion_actividad_id, empleado_id, periodo_laboral_id, registrada_en, origen, adicional_al_publico,
                     registrada_por, motivo_registro_manual)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?) RETURNING id
                """, Long.class, a.sesionId(), a.empleadoId().valor(), a.periodoLaboralId().valor(),
                Timestamp.from(a.registradaEn()), a.origen().name(), a.adicionalAlPublico(),
                a.registradaPor() == null ? null : a.registradaPor().valor(), a.motivoRegistroManual());
        return porId(id).orElseThrow();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Asistencia> porId(long id) {
        return jdbc.query("SELECT * FROM capacitaciones.asistencia_actividad WHERE id = ?", this::fila, id)
                .stream().findFirst();
    }

    @Override
    @Transactional(readOnly = true)
    public List<Asistencia> deSesion(long sesionId) {
        return jdbc.query("""
                SELECT * FROM capacitaciones.asistencia_actividad WHERE sesion_actividad_id = ? ORDER BY registrada_en
                """, this::fila, sesionId);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Asistencia> deEmpleado(EmpleadoId empleado) {
        return jdbc.query("""
                SELECT * FROM capacitaciones.asistencia_actividad WHERE empleado_id = ? ORDER BY registrada_en DESC
                """, this::fila, empleado.valor());
    }

    @Override
    @Transactional(readOnly = true)
    public boolean hayAsistencias(long sesionId) {
        return Boolean.TRUE.equals(jdbc.queryForObject(
                "SELECT EXISTS (SELECT 1 FROM capacitaciones.asistencia_actividad WHERE sesion_actividad_id = ?)",
                Boolean.class, sesionId));
    }

    @Override
    public void registrarResultadoDeQuiz(long asistenciaId, long cuestionarioId, BigDecimal puntaje,
                                        Boolean apruebaMinimo, Instant respondidoEn, Map<Long, Long> respuestas) {
        int filas = jdbc.update("""
                UPDATE capacitaciones.asistencia_actividad
                   SET cuestionario_id = ?, puntaje = ?, aprueba_minimo = ?, respondido_en = ?
                 WHERE id = ? AND respondido_en IS NULL
                """, cuestionarioId, puntaje, apruebaMinimo, Timestamp.from(respondidoEn), asistenciaId);
        if (filas == 0) {
            throw new co.recuca.compartido.dominio.ReglaDeNegocioViolada("QUIZ_YA_RESPONDIDO",
                    "El cuestionario ya fue respondido.");
        }
        respuestas.forEach((pregunta, opcion) -> jdbc.update("""
                INSERT INTO capacitaciones.respuesta_quiz (asistencia_actividad_id, pregunta_quiz_id, opcion_pregunta_id)
                VALUES (?, ?, ?)
                """, asistenciaId, pregunta, opcion));
    }

    @Override
    @Transactional(readOnly = true)
    public Map<Long, Long> respuestasDe(long asistenciaId) {
        Map<Long, Long> r = new LinkedHashMap<>();
        jdbc.query("""
                SELECT pregunta_quiz_id, opcion_pregunta_id FROM capacitaciones.respuesta_quiz
                 WHERE asistencia_actividad_id = ?
                """, rs -> { r.put(rs.getLong(1), rs.getLong(2)); }, asistenciaId);
        return r;
    }

    private Asistencia fila(ResultSet rs, int i) throws SQLException {
        long por = rs.getLong("registrada_por");
        boolean sinPor = rs.wasNull();
        long cuestionario = rs.getLong("cuestionario_id");
        boolean sinCuestionario = rs.wasNull();
        boolean aprueba = rs.getBoolean("aprueba_minimo");
        boolean sinAprueba = rs.wasNull();
        Timestamp respondido = rs.getTimestamp("respondido_en");
        return new Asistencia(rs.getLong("id"), rs.getLong("sesion_actividad_id"),
                EmpleadoId.de(rs.getLong("empleado_id")), PeriodoLaboralId.de(rs.getLong("periodo_laboral_id")),
                rs.getTimestamp("registrada_en").toInstant(), OrigenDeAsistencia.valueOf(rs.getString("origen")),
                rs.getBoolean("adicional_al_publico"), sinPor ? null : CuentaAccesoId.de(por),
                rs.getString("motivo_registro_manual"), sinCuestionario ? null : cuestionario,
                rs.getBigDecimal("puntaje"), sinAprueba ? null : aprueba,
                respondido == null ? null : respondido.toInstant());
    }
}
