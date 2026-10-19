package co.recuca.arranque.persistencia;

import co.recuca.compartido.dominio.EmpleadoId;
import co.recuca.novedades.aplicacion.puerto.MarcacionesDelEmpleado;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * CU-051, CU-052, CU-053 · lectura de {@code asistencia.marcacion} (M07,
 * puerto diminuto, DEC-166). Mientras M07 no exista, estas consultas
 * siempre devuelven vacío o cero — la tabla no tiene filas hasta que un
 * sincronizador de Hikvision o CU-054 las escriba.
 */
@Repository
@Transactional(readOnly = true)
public class MarcacionesDelEmpleadoAdaptador implements MarcacionesDelEmpleado {

    private final JdbcTemplate jdbc;

    public MarcacionesDelEmpleadoAdaptador(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public List<Marcacion> delMes(EmpleadoId empleadoId, YearMonth mes) {
        return jdbc.query("""
                SELECT fecha_local, ocurrida_en, tipo, origen FROM asistencia.marcacion
                 WHERE empleado_id = ? AND fecha_local >= ? AND fecha_local <= ?
                 ORDER BY ocurrida_en
                """, (rs, i) -> new Marcacion(rs.getDate("fecha_local").toLocalDate(),
                        rs.getTimestamp("ocurrida_en").toInstant(), rs.getString("tipo"), rs.getString("origen")),
                empleadoId.valor(), mes.atDay(1), mes.atEndOfMonth());
    }

    @Override
    public Map<Long, Long> diasConMarcacionPorEmpleado(YearMonth mes) {
        return jdbc.query("""
                SELECT empleado_id, count(DISTINCT fecha_local) AS dias FROM asistencia.marcacion
                 WHERE fecha_local >= ? AND fecha_local <= ?
                 GROUP BY empleado_id
                """, rs -> {
            Map<Long, Long> resultado = new HashMap<>();
            while (rs.next()) {
                resultado.put(rs.getLong("empleado_id"), rs.getLong("dias"));
            }
            return resultado;
        }, mes.atDay(1), mes.atEndOfMonth());
    }

    @Override
    public List<MarcacionDelDia> delDia(LocalDate fecha) {
        return jdbc.query("""
                SELECT empleado_id, ocurrida_en, tipo, origen FROM asistencia.marcacion
                 WHERE fecha_local = ?
                 ORDER BY ocurrida_en
                """, (rs, i) -> new MarcacionDelDia(rs.getLong("empleado_id"),
                        rs.getTimestamp("ocurrida_en").toInstant(), rs.getString("tipo"), rs.getString("origen")),
                fecha);
    }
}
