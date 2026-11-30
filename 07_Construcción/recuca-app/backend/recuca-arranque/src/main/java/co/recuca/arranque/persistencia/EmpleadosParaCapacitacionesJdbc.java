package co.recuca.arranque.persistencia;

import co.recuca.capacitaciones.aplicacion.puerto.EmpleadosParaCapacitaciones;
import co.recuca.capacitaciones.dominio.PublicoObjetivo;
import co.recuca.compartido.dominio.EmpleadoId;
import co.recuca.compartido.dominio.PeriodoLaboralId;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * M09 lee de M02 por este puerto (DEC-066, DEC-205): nombre, cédula, correo,
 * cargo y área actuales, si está activo y su periodo laboral vigente.
 *
 * <p>El público POR_AREA se compara con el área del cargo ACTUAL del empleado
 * (RN-21): así un empleado que cambia de cargo queda incluido o excluido según
 * corresponda el día que se resuelve (CU-071 FA-03).</p>
 */
@Repository
@Transactional(readOnly = true)
public class EmpleadosParaCapacitacionesJdbc implements EmpleadosParaCapacitaciones {

    private static final String SELECT = """
            SELECT e.id, e.nombres || ' ' || e.apellidos AS nombre, e.identidad_numero, e.correo,
                   c.nombre AS cargo, c.area_dependencia AS area, e.estado = 'ACTIVO' AS activo
              FROM empleados.empleado e
              LEFT JOIN empleados.cargo c ON c.id = e.cargo_id
            """;

    private final JdbcTemplate jdbc;
    private final NamedParameterJdbcTemplate nombrado;

    public EmpleadosParaCapacitacionesJdbc(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
        this.nombrado = new NamedParameterJdbcTemplate(jdbc);
    }

    @Override
    public List<Empleado> activosSegun(PublicoObjetivo publico) {
        String orden = " ORDER BY e.apellidos, e.nombres";
        return switch (publico.tipo()) {
            case TODOS -> jdbc.query(SELECT + " WHERE e.estado = 'ACTIVO'" + orden, this::fila);
            case POR_CARGO -> nombrado.query(SELECT + " WHERE e.estado = 'ACTIVO' AND e.cargo_id IN (:lista)" + orden,
                    Map.of("lista", List.copyOf(publico.cargoIds())), this::fila);
            case POR_AREA -> nombrado.query(SELECT + " WHERE e.estado = 'ACTIVO' AND c.area_dependencia IN (:lista)"
                    + orden, Map.of("lista", List.copyOf(publico.areas())), this::fila);
            case EMPLEADOS_ESPECIFICOS -> nombrado.query(SELECT + " WHERE e.estado = 'ACTIVO' AND e.id IN (:lista)"
                    + orden, Map.of("lista", publico.empleados().stream().map(EmpleadoId::valor).toList()), this::fila);
        };
    }

    @Override
    public Map<EmpleadoId, Empleado> porIds(Collection<EmpleadoId> ids) {
        Map<EmpleadoId, Empleado> r = new LinkedHashMap<>();
        if (ids.isEmpty()) return r;
        nombrado.query(SELECT + " WHERE e.id IN (:lista)",
                        Map.of("lista", ids.stream().map(EmpleadoId::valor).distinct().toList()), this::fila)
                .forEach(e -> r.put(e.id(), e));
        return r;
    }

    @Override
    public Optional<Empleado> porId(EmpleadoId id) {
        return jdbc.query(SELECT + " WHERE e.id = ?", this::fila, id.valor()).stream().findFirst();
    }

    @Override
    public Optional<PeriodoLaboralId> periodoVigente(EmpleadoId id) {
        return jdbc.queryForList("""
                SELECT p.id FROM empleados.periodo_laboral p
                  JOIN empleados.empleado e ON e.id = p.empleado_id
                 WHERE p.empleado_id = ? AND p.estado = 'VIGENTE' AND e.estado = 'ACTIVO'
                """, Long.class, id.valor()).stream().findFirst().map(PeriodoLaboralId::de);
    }

    @Override
    public List<EmpleadoActivoConPeriodo> activosConPeriodo() {
        return jdbc.query(SELECT.replace("FROM empleados.empleado e",
                        "FROM empleados.empleado e JOIN empleados.periodo_laboral p ON p.empleado_id = e.id "
                        + "AND p.estado = 'VIGENTE'").replace("SELECT e.id,", "SELECT p.id AS periodo_id, e.id,")
                        + " WHERE e.estado = 'ACTIVO' ORDER BY e.apellidos, e.nombres",
                (rs, i) -> new EmpleadoActivoConPeriodo(fila(rs, i), PeriodoLaboralId.de(rs.getLong("periodo_id"))));
    }

    private Empleado fila(ResultSet rs, int i) throws SQLException {
        return new Empleado(EmpleadoId.de(rs.getLong("id")), rs.getString("nombre"), rs.getString("identidad_numero"),
                rs.getString("correo"), rs.getString("cargo"), rs.getString("area"), rs.getBoolean("activo"));
    }
}
