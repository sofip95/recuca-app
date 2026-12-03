package co.recuca.arranque.persistencia;

import co.recuca.compartido.dominio.EmpleadoId;
import co.recuca.novedades.aplicacion.puerto.EmpleadosActivos;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/** CU-053 · el listado de empleados activos con su cargo, para el consolidado general y su filtro (FA-01). */
@Repository
@Transactional(readOnly = true)
public class EmpleadosActivosAdaptador implements EmpleadosActivos {

    private final JdbcTemplate jdbc;

    public EmpleadosActivosAdaptador(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public List<Resumen> listar(Long cargoId, String area) {
        return jdbc.query("""
                SELECT e.id, e.nombres || ' ' || e.apellidos AS nombre, c.nombre AS cargo, c.area_dependencia AS area
                  FROM empleados.empleado e
                  LEFT JOIN empleados.cargo c ON c.id = e.cargo_id
                 WHERE e.estado = 'ACTIVO'
                   AND (?::bigint IS NULL OR e.cargo_id = ?)
                   AND (?::text IS NULL OR c.area_dependencia = ?)
                 ORDER BY e.apellidos, e.nombres
                """, (rs, i) -> new Resumen(EmpleadoId.de(rs.getLong("id")), rs.getString("nombre"),
                        rs.getString("cargo"), rs.getString("area")),
                cargoId, cargoId, area, area);
    }
}
