package co.recuca.arranque.persistencia;

import co.recuca.compartido.dominio.EmpleadoId;
import co.recuca.compartido.dominio.PeriodoLaboralId;
import co.recuca.documental.aplicacion.puerto.PeriodoLaboralVigenteDelEmpleado;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

/**
 * Adaptador del puerto {@link PeriodoLaboralVigenteDelEmpleado} (CU-021
 * precondición, DEC-066). Consulta {@code empleados.periodo_laboral}
 * directamente por SQL, sin pasar por {@code PeriodoLaboralRepositorio} de
 * M02: este puerto es de solo lectura y devuelve un identificador, y solo
 * {@code recuca-arranque} puede depender a la vez de {@code recuca-documental}
 * y de la tabla de M02 (Arquitectura.md §3).
 */
@Repository
@Transactional(readOnly = true)
public class PeriodoLaboralVigenteDelEmpleadoAdaptador implements PeriodoLaboralVigenteDelEmpleado {

    private final JdbcTemplate jdbc;

    public PeriodoLaboralVigenteDelEmpleadoAdaptador(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public Optional<PeriodoLaboralId> de(EmpleadoId empleadoId) {
        try {
            Long id = jdbc.queryForObject(
                    "SELECT id FROM empleados.periodo_laboral WHERE empleado_id = ? AND estado = 'VIGENTE'",
                    Long.class, empleadoId.valor());
            return Optional.of(PeriodoLaboralId.de(id));
        } catch (EmptyResultDataAccessException noHayVigente) {
            return Optional.empty();
        }
    }
}
