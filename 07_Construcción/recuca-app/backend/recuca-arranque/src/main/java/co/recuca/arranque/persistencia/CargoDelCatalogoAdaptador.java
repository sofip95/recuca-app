package co.recuca.arranque.persistencia;

import co.recuca.contratos.aplicacion.puerto.CargoDelCatalogo;
import co.recuca.contratos.dominio.CargoId;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

/**
 * Adaptador del puerto {@link CargoDelCatalogo} (CU-031 paso 2, RF-CON-05,
 * DEC-066). SQL directo sobre {@code empleados.cargo}, mismo motivo que
 * {@link PeriodoLaboralVigenteDelEmpleadoAdaptador}: es de solo lectura, y
 * solo {@code recuca-arranque} puede depender a la vez de M02 y M04.
 */
@Repository
@Transactional(readOnly = true)
public class CargoDelCatalogoAdaptador implements CargoDelCatalogo {

    private final JdbcTemplate jdbc;

    public CargoDelCatalogoAdaptador(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public Optional<String> areaDependenciaDe(CargoId cargoId) {
        try {
            String area = jdbc.queryForObject(
                    "SELECT area_dependencia FROM empleados.cargo WHERE id = ?", String.class, cargoId.valor());
            return Optional.of(area);
        } catch (EmptyResultDataAccessException noExiste) {
            return Optional.empty();
        }
    }

    @Override
    public Optional<String> nombreDe(CargoId cargoId) {
        try {
            return Optional.of(jdbc.queryForObject(
                    "SELECT nombre::text FROM empleados.cargo WHERE id = ?", String.class, cargoId.valor()));
        } catch (EmptyResultDataAccessException noExiste) {
            return Optional.empty();
        }
    }
}
