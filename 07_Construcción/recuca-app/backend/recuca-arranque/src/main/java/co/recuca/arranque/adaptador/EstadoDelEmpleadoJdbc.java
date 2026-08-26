package co.recuca.arranque.adaptador;

import co.recuca.compartido.dominio.EmpleadoId;
import co.recuca.seguridad.aplicacion.puerto.EstadoDelEmpleado;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

/**
 * Resuelve el puerto {@link EstadoDelEmpleado} con una consulta de tres columnas.
 *
 * <p>Es una lectura directa a la tabla del otro contexto y no una llamada al
 * módulo de empleados. Se admite porque cumple tres condiciones: es de solo
 * lectura, no arrastra ninguna regla de negocio y devuelve datos que M01
 * necesita para aplicar SUS propias reglas (RN-11 y RF-USR-01). Si algún día
 * hiciera falta lógica del contexto de empleados, este adaptador debe pasar a
 * llamar a M02 en vez de consultar su tabla.</p>
 */
@Component
@Transactional(readOnly = true)
public class EstadoDelEmpleadoJdbc implements EstadoDelEmpleado {

    private static final String CONSULTA = """
            SELECT id, estado = 'ACTIVO' AS activo, correo::text AS correo
            FROM empleados.empleado WHERE id = ?
            """;

    private final JdbcTemplate jdbc;

    public EstadoDelEmpleadoJdbc(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public Optional<Ficha> de(EmpleadoId empleadoId) {
        return jdbc.query(CONSULTA,
                (rs, n) -> new Ficha(EmpleadoId.de(rs.getLong("id")),
                        rs.getBoolean("activo"), rs.getString("correo")),
                empleadoId.valor()).stream().findFirst();
    }
}
