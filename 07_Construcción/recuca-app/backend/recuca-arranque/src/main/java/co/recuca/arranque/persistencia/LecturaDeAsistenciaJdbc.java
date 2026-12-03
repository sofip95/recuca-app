package co.recuca.arranque.persistencia;

import co.recuca.reportes.aplicacion.puerto.LecturaDeAsistencia;
import co.recuca.reportes.dominio.RangoDelReporte;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * CU-116 · el reporte de asistencia y novedades (M13, DEC-204). Solo lectura.
 *
 * <p>Los días salen de {@code reportes.v_calendario_empleado} (V10): una
 * fila por día y por marcación o novedad aprobada, de modo que contar fechas
 * distintas da los días con marcación y los días cubiertos sin contar dos
 * veces un día con dos marcaciones o con dos novedades traslapadas. La vista
 * ya existía para eso (CU-051, CU-053) y no compara nada contra una jornada
 * (RN-17).</p>
 */
@Repository
@Transactional(readOnly = true)
public class LecturaDeAsistenciaJdbc implements LecturaDeAsistencia {

    private final JdbcTemplate jdbc;

    public LecturaDeAsistenciaJdbc(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public List<EmpleadoDelReporte> empleadosActivos(Long cargoId, String area) {
        return jdbc.query("""
                SELECT e.id, e.nombres || ' ' || e.apellidos AS nombre, e.identidad_numero AS cedula,
                       e.cargo_id, c.nombre AS cargo, c.area_dependencia AS area
                  FROM empleados.empleado e
                  LEFT JOIN empleados.cargo c ON c.id = e.cargo_id
                 WHERE e.estado = 'ACTIVO'
                   AND (?::bigint IS NULL OR e.cargo_id = ?)
                   AND (?::text IS NULL OR c.area_dependencia = ?)
                 ORDER BY e.apellidos, e.nombres
                """, (rs, i) -> new EmpleadoDelReporte(rs.getLong("id"), rs.getString("nombre"),
                        rs.getString("cedula"), (Long) rs.getObject("cargo_id", Long.class), rs.getString("cargo"),
                        rs.getString("area")),
                cargoId, cargoId, area, area);
    }

    @Override
    public Map<Long, Long> diasConMarcacion(RangoDelReporte rango) {
        return diasDistintos("MARCACION", rango);
    }

    @Override
    public Map<Long, Long> diasCubiertosPorNovedades(RangoDelReporte rango) {
        return diasDistintos("NOVEDAD", rango);
    }

    @Override
    public Map<Long, Map<String, Long>> diasCubiertosPorTipo(RangoDelReporte rango) {
        return jdbc.query("""
                SELECT empleado_id, detalle AS tipo, count(DISTINCT fecha) AS dias
                  FROM reportes.v_calendario_empleado
                 WHERE clase = 'NOVEDAD' AND fecha BETWEEN ? AND ?
                 GROUP BY empleado_id, detalle
                """, rs -> {
            Map<Long, Map<String, Long>> resultado = new HashMap<>();
            while (rs.next()) {
                resultado.computeIfAbsent(rs.getLong("empleado_id"), k -> new HashMap<>())
                        .put(rs.getString("tipo"), rs.getLong("dias"));
            }
            return resultado;
        }, rango.desde(), rango.hasta());
    }

    private Map<Long, Long> diasDistintos(String clase, RangoDelReporte rango) {
        return jdbc.query("""
                SELECT empleado_id, count(DISTINCT fecha) AS dias
                  FROM reportes.v_calendario_empleado
                 WHERE clase = ? AND fecha BETWEEN ? AND ?
                 GROUP BY empleado_id
                """, rs -> {
            Map<Long, Long> resultado = new HashMap<>();
            while (rs.next()) {
                resultado.put(rs.getLong("empleado_id"), rs.getLong("dias"));
            }
            return resultado;
        }, clase, rango.desde(), rango.hasta());
    }
}
