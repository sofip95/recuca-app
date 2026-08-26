package co.recuca.arranque.adaptador;

import co.recuca.compartido.dominio.EmpleadoId;
import co.recuca.empleados.aplicacion.puerto.AccesoDelEmpleado;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

/**
 * Resuelve el puerto {@link AccesoDelEmpleado} con una consulta de dos columnas.
 *
 * <p>Es el simétrico de {@code EstadoDelEmpleadoJdbc}, que hace lo mismo en la
 * otra dirección: allí M01 pregunta por el estado del empleado, aquí M02 pregunta
 * por el de su cuenta. Los dos contextos siguen sin conocerse, y este módulo —que
 * es el único que conoce a los dos— es el que traduce.</p>
 *
 * <p>Se admite leer directamente la tabla del otro contexto porque cumple las
 * mismas tres condiciones: es de solo lectura, no arrastra ninguna regla de
 * negocio de M01 y devuelve el dato que M02 necesita para aplicar la suya
 * (CU-008 FE-01 y CU-009 paso 3). Si algún día hiciera falta lógica de seguridad
 * —por ejemplo distinguir un primer ingreso con credencial inicial de uno
 * normal—, este adaptador debe pasar a llamar a M01 en vez de consultar su
 * tabla.</p>
 *
 * <p><b>Sin fila no hay cuenta, y sin cuenta el correo es corregible.</b> Un
 * empleado sin cuenta devuelve vacío, y {@code yaInicioSesionAlgunaVez} lo
 * traduce a {@code false}: no ha entrado nunca, igual que uno que tiene cuenta y
 * no la ha usado. Los dos casos deben responder lo mismo (CU-008 FA-01).</p>
 */
@Component
@Transactional(readOnly = true)
public class AccesoDelEmpleadoJdbc implements AccesoDelEmpleado {

    private static final String CONSULTA = """
            SELECT estado, (primer_ingreso_en IS NOT NULL) AS ya_ingreso
              FROM seguridad.cuenta_acceso
             WHERE empleado_id = ?
            """;

    private final JdbcTemplate jdbc;

    public AccesoDelEmpleadoJdbc(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public Optional<ResumenDeCuenta> resumenDe(EmpleadoId empleadoId) {
        return jdbc.query(CONSULTA,
                (rs, n) -> new ResumenDeCuenta(rs.getString("estado"), rs.getBoolean("ya_ingreso")),
                empleadoId.valor()).stream().findFirst();
    }
}
