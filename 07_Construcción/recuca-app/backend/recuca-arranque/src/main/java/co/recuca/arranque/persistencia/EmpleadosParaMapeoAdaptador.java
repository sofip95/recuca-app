package co.recuca.arranque.persistencia;

import co.recuca.asistencia.aplicacion.puerto.EmpleadosParaMapeo;
import co.recuca.compartido.dominio.EmpleadoId;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

/**
 * CU-058 · puerto diminuto hacia M02 (DEC-066), mismo criterio que {@link
 * EmpleadosActivosAdaptador}: lectura directa contra {@code
 * empleados.empleado}, sin pasar por {@code EmpleadoRepositorio} para no
 * descifrar los hábitos de vida y salud por una consulta que no los necesita.
 */
@Repository
@Transactional(readOnly = true)
public class EmpleadosParaMapeoAdaptador implements EmpleadosParaMapeo {

    private final JdbcTemplate jdbc;

    public EmpleadosParaMapeoAdaptador(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public List<Resumen> listarActivos() {
        return jdbc.query("""
                SELECT id, identidad_numero, nombres || ' ' || apellidos AS nombre
                  FROM empleados.empleado
                 WHERE estado = 'ACTIVO'
                 ORDER BY apellidos, nombres
                """, (rs, i) -> new Resumen(EmpleadoId.de(rs.getLong("id")), rs.getString("identidad_numero"),
                        rs.getString("nombre"), false));
    }

    @Override
    public Optional<Resumen> consultar(EmpleadoId empleadoId) {
        return jdbc.query("""
                SELECT id, identidad_numero, nombres || ' ' || apellidos AS nombre, estado
                  FROM empleados.empleado
                 WHERE id = ?
                """, (rs, i) -> new Resumen(EmpleadoId.de(rs.getLong("id")), rs.getString("identidad_numero"),
                        rs.getString("nombre"), !"ACTIVO".equals(rs.getString("estado"))),
                empleadoId.valor())
                .stream().findFirst();
    }
}
