package co.recuca.arranque.persistencia;

import co.recuca.capacitaciones.aplicacion.puerto.InduccionRepositorio;
import co.recuca.capacitaciones.dominio.EstadoDeInduccion;
import co.recuca.capacitaciones.dominio.Induccion;
import co.recuca.capacitaciones.dominio.OrigenDeResultadoDeInduccion;
import co.recuca.capacitaciones.dominio.ResultadoDeInduccion;
import co.recuca.compartido.dominio.CuentaAccesoId;
import co.recuca.compartido.dominio.EmpleadoId;
import co.recuca.compartido.dominio.PeriodoLaboralId;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * M09 · {@code capacitaciones.induccion}, {@code resultado_induccion},
 * {@code respuesta_induccion} y {@code aviso_induccion} (CU-082, DEC-205).
 * La unicidad del resultado por periodo laboral la garantiza
 * {@code uq_resultado_induccion}.
 */
@Repository
@Transactional
public class InduccionJdbc implements InduccionRepositorio {

    private final JdbcTemplate jdbc;

    public InduccionJdbc(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public Induccion crear(Induccion i) {
        Long id = jdbc.queryForObject("""
                INSERT INTO capacitaciones.induccion (nombre, url_contenido, estado, creada_en) VALUES (?, ?, ?, ?)
                RETURNING id
                """, Long.class, i.nombre(), i.urlContenido(), i.estado().name(), Timestamp.from(i.creadaEn()));
        return new Induccion(id, i.nombre(), i.urlContenido(), i.estado(), i.creadaEn());
    }

    @Override
    public void actualizar(Induccion i) {
        jdbc.update("UPDATE capacitaciones.induccion SET nombre = ?, url_contenido = ?, estado = ? WHERE id = ?",
                i.nombre(), i.urlContenido(), i.estado().name(), i.id());
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Induccion> porId(long id) {
        return jdbc.query("SELECT * FROM capacitaciones.induccion WHERE id = ?", this::induccion, id)
                .stream().findFirst();
    }

    @Override
    @Transactional(readOnly = true)
    public List<Induccion> listar() {
        return jdbc.query("SELECT * FROM capacitaciones.induccion ORDER BY estado, nombre", this::induccion);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<ResultadoDeInduccion> resultadoEnPeriodo(long induccionId, PeriodoLaboralId periodo) {
        return jdbc.query("""
                SELECT * FROM capacitaciones.resultado_induccion WHERE induccion_id = ? AND periodo_laboral_id = ?
                """, this::resultado, induccionId, periodo.valor()).stream().findFirst();
    }

    @Override
    public ResultadoDeInduccion registrarResultado(ResultadoDeInduccion r, Map<Long, Long> respuestas) {
        Long id = jdbc.queryForObject("""
                INSERT INTO capacitaciones.resultado_induccion
                    (induccion_id, empleado_id, periodo_laboral_id, presentada_en, puntaje, origen, registrado_por,
                     cuestionario_id, aprueba_minimo, motivo_registro_manual)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?) RETURNING id
                """, Long.class, r.induccionId(), r.empleadoId().valor(), r.periodoLaboralId().valor(),
                Timestamp.from(r.presentadaEn()), r.puntaje(), r.origen().name(),
                r.registradoPor() == null ? null : r.registradoPor().valor(), r.cuestionarioId(), r.apruebaMinimo(),
                r.motivoRegistroManual());
        respuestas.forEach((pregunta, opcion) -> jdbc.update("""
                INSERT INTO capacitaciones.respuesta_induccion (resultado_induccion_id, pregunta_quiz_id, opcion_pregunta_id)
                VALUES (?, ?, ?)
                """, id, pregunta, opcion));
        return resultadoPorId(id).orElseThrow();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<ResultadoDeInduccion> resultadoPorId(long id) {
        return jdbc.query("SELECT * FROM capacitaciones.resultado_induccion WHERE id = ?", this::resultado, id)
                .stream().findFirst();
    }

    @Override
    @Transactional(readOnly = true)
    public List<ResultadoDeInduccion> resultados(long induccionId) {
        return jdbc.query("""
                SELECT * FROM capacitaciones.resultado_induccion WHERE induccion_id = ? ORDER BY presentada_en DESC
                """, this::resultado, induccionId);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ResultadoDeInduccion> resultadosDeEmpleado(EmpleadoId empleado) {
        return jdbc.query("""
                SELECT * FROM capacitaciones.resultado_induccion WHERE empleado_id = ? ORDER BY presentada_en DESC
                """, this::resultado, empleado.valor());
    }

    @Override
    @Transactional(readOnly = true)
    public Map<Long, Long> respuestasDe(long resultadoId) {
        Map<Long, Long> r = new LinkedHashMap<>();
        jdbc.query("""
                SELECT pregunta_quiz_id, opcion_pregunta_id FROM capacitaciones.respuesta_induccion
                 WHERE resultado_induccion_id = ?
                """, rs -> { r.put(rs.getLong(1), rs.getLong(2)); }, resultadoId);
        return r;
    }

    @Override
    @Transactional(readOnly = true)
    public boolean fueAvisado(long induccionId, PeriodoLaboralId periodo) {
        return Boolean.TRUE.equals(jdbc.queryForObject("""
                SELECT EXISTS (SELECT 1 FROM capacitaciones.aviso_induccion
                                WHERE induccion_id = ? AND periodo_laboral_id = ?)
                """, Boolean.class, induccionId, periodo.valor()));
    }

    @Override
    public void registrarAviso(long induccionId, PeriodoLaboralId periodo, Instant cuando) {
        jdbc.update("""
                INSERT INTO capacitaciones.aviso_induccion (induccion_id, periodo_laboral_id, avisado_en)
                VALUES (?, ?, ?) ON CONFLICT DO NOTHING
                """, induccionId, periodo.valor(), Timestamp.from(cuando));
    }

    private Induccion induccion(ResultSet rs, int i) throws SQLException {
        return new Induccion(rs.getLong("id"), rs.getString("nombre"), rs.getString("url_contenido"),
                EstadoDeInduccion.valueOf(rs.getString("estado")), rs.getTimestamp("creada_en").toInstant());
    }

    private ResultadoDeInduccion resultado(ResultSet rs, int i) throws SQLException {
        long por = rs.getLong("registrado_por");
        boolean sinPor = rs.wasNull();
        long cuestionario = rs.getLong("cuestionario_id");
        boolean sinCuestionario = rs.wasNull();
        boolean aprueba = rs.getBoolean("aprueba_minimo");
        boolean sinAprueba = rs.wasNull();
        return new ResultadoDeInduccion(rs.getLong("id"), rs.getLong("induccion_id"),
                EmpleadoId.de(rs.getLong("empleado_id")), PeriodoLaboralId.de(rs.getLong("periodo_laboral_id")),
                rs.getTimestamp("presentada_en").toInstant(), rs.getBigDecimal("puntaje"), sinAprueba ? null : aprueba,
                OrigenDeResultadoDeInduccion.valueOf(rs.getString("origen")), sinPor ? null : CuentaAccesoId.de(por),
                sinCuestionario ? null : cuestionario, rs.getString("motivo_registro_manual"));
    }
}
