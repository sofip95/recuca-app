package co.recuca.arranque.adaptador;

import co.recuca.compartido.dominio.EmpleadoId;
import co.recuca.compartido.dominio.RecursoNoEncontrado;
import co.recuca.seguridad.aplicacion.puerto.ProveedorDeCredencialesIniciales;
import co.recuca.seguridad.dominio.ContrasenaEnClaro;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.util.Optional;

/**
 * Lee el número de documento del empleado, que RF-USR-13 usa como credencial
 * inicial y RF-USR-08 prohíbe como contraseña.
 *
 * <p>Consulta directa en lugar de invocar al módulo de empleados: es un solo
 * campo, de solo lectura, y montar una llamada entre módulos por él añadiría
 * acoplamiento sin ninguna regla de negocio que justificarlo. La dependencia
 * sigue invertida —M01 depende del puerto, no de M02— porque quien conoce la
 * tabla es este adaptador, que vive en la capa externa.</p>
 */
@Component
public class CredencialesDesdeEmpleados implements ProveedorDeCredencialesIniciales {

    private static final String CONSULTA =
            "SELECT identidad_numero::text FROM empleados.empleado WHERE id = ?";

    private final JdbcTemplate jdbc;

    public CredencialesDesdeEmpleados(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public ContrasenaEnClaro credencialInicialDe(EmpleadoId empleadoId) {
        return ContrasenaEnClaro.deTextoDelBorde(documento(empleadoId)
                .orElseThrow(() -> new RecursoNoEncontrado(
                        "No existe el empleado " + empleadoId + " del que derivar la credencial inicial.")));
    }

    @Override
    public Optional<String> documentoDelTitular(EmpleadoId empleadoId) {
        return documento(empleadoId);
    }

    private Optional<String> documento(EmpleadoId empleadoId) {
        try {
            return Optional.ofNullable(jdbc.queryForObject(CONSULTA, String.class, empleadoId.valor()));
        } catch (EmptyResultDataAccessException e) {
            return Optional.empty();
        }
    }
}
