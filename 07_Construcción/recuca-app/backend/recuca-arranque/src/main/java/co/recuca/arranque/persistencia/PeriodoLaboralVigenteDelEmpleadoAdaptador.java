package co.recuca.arranque.persistencia;

import co.recuca.compartido.dominio.EmpleadoId;
import co.recuca.compartido.dominio.PeriodoLaboralId;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.Optional;

/**
 * Adaptador de los puertos {@code PeriodoLaboralVigenteDelEmpleado} de M03
 * (CU-021 precondición, DEC-066), M04 (CU-031 FE-03) y M05 (CU-040/044/045)
 * a la vez: son la misma consulta de una sola fila, y cada módulo declara su
 * propia interfaz por la regla de fronteras (Arquitectura.md §3) — nada
 * impide que la misma clase, aquí en {@code recuca-arranque}, implemente las
 * tres en vez de repetir esta consulta en tres adaptadores idénticos.
 *
 * <p>Consulta {@code empleados.periodo_laboral} directamente por SQL, sin
 * pasar por {@code PeriodoLaboralRepositorio} de M02: este puerto es de solo
 * lectura y devuelve un identificador, y solo {@code recuca-arranque} puede
 * depender a la vez de M03/M04/M05 y de la tabla de M02.
 */
@Repository
@Transactional(readOnly = true)
public class PeriodoLaboralVigenteDelEmpleadoAdaptador
        implements co.recuca.documental.aplicacion.puerto.PeriodoLaboralVigenteDelEmpleado,
                   co.recuca.contratos.aplicacion.puerto.PeriodoLaboralVigenteDelEmpleado,
                   co.recuca.novedades.aplicacion.puerto.PeriodoLaboralVigenteDelEmpleado,
                   co.recuca.documental.aplicacion.puerto.VinculoCerradoDelRetirado {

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

    /** Solo M05 (DEC-214). */
    @Override
    public Optional<LocalDate> inicioDe(EmpleadoId empleadoId) {
        return jdbc.query("SELECT fecha_inicio FROM empleados.periodo_laboral "
                        + "WHERE empleado_id = ? AND estado = 'VIGENTE'",
                (rs, i) -> rs.getDate(1).toLocalDate(), empleadoId.valor()).stream().findFirst();
    }

    /**
     * {@code VinculoCerradoDelRetirado} de M03 (CU-017 FA-01, DEC-207): el
     * vínculo de número más alto de un empleado RETIRADO, que es el que cerró
     * su retiro. Con un empleado activo, vacío.
     */
    @Override
    public Optional<PeriodoLaboralId> vinculoQueCerroElRetiro(EmpleadoId empleadoId) {
        return jdbc.query("""
                        SELECT p.id
                          FROM empleados.periodo_laboral p
                          JOIN empleados.empleado e ON e.id = p.empleado_id
                         WHERE p.empleado_id = ? AND e.estado = 'RETIRADO' AND p.estado = 'CERRADO'
                         ORDER BY p.numero_vinculo DESC
                         LIMIT 1
                        """, (rs, i) -> PeriodoLaboralId.de(rs.getLong(1)), empleadoId.valor())
                .stream().findFirst();
    }
}
