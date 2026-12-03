package co.recuca.arranque.persistencia;

import co.recuca.compartido.dominio.EmpleadoId;
import co.recuca.compartido.dominio.PeriodoLaboralId;
import co.recuca.novedades.aplicacion.puerto.SaldoDeVacacionesRepositorio;
import co.recuca.novedades.dominio.SaldoDeVacaciones;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Optional;

/**
 * Persistencia de {@link SaldoDeVacaciones} ({@code novedades.saldo_vacaciones}, CU-045).
 *
 * <p>{@code ON CONFLICT (periodo_laboral_id) DO UPDATE}: la primera vez que
 * se ajusta un periodo sin fila, la crea; las siguientes, la sustituye.
 * {@code uq_saldo_periodo} es la restricción que hace de esto un «upsert»
 * seguro frente a una carrera entre dos ajustes simultáneos.</p>
 */
@Repository
@Transactional
public class SaldoDeVacacionesAdaptador implements SaldoDeVacacionesRepositorio {

    private final JdbcTemplate jdbc;

    public SaldoDeVacacionesAdaptador(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<SaldoDeVacaciones> de(PeriodoLaboralId periodoLaboralId) {
        try {
            return Optional.of(jdbc.queryForObject("""
                    SELECT empleado_id, periodo_laboral_id, dias_disponibles, observacion, actualizado_en
                      FROM novedades.saldo_vacaciones WHERE periodo_laboral_id = ?
                    """, (rs, i) -> SaldoDeVacaciones.rehidratar(
                            EmpleadoId.de(rs.getLong("empleado_id")),
                            PeriodoLaboralId.de(rs.getLong("periodo_laboral_id")),
                            rs.getBigDecimal("dias_disponibles"),
                            rs.getString("observacion"),
                            rs.getTimestamp("actualizado_en").toInstant()),
                    periodoLaboralId.valor()));
        } catch (EmptyResultDataAccessException sinFila) {
            return Optional.empty();
        }
    }

    @Override
    public SaldoDeVacaciones guardar(SaldoDeVacaciones saldo) {
        jdbc.update("""
                INSERT INTO novedades.saldo_vacaciones (empleado_id, periodo_laboral_id, dias_disponibles, observacion)
                VALUES (?, ?, ?, ?)
                ON CONFLICT (periodo_laboral_id) DO UPDATE
                    SET dias_disponibles = EXCLUDED.dias_disponibles,
                        observacion = EXCLUDED.observacion,
                        actualizado_en = now()
                """,
                saldo.empleadoId().valor(), saldo.periodoLaboralId().valor(),
                (BigDecimal) saldo.diasDisponibles(), saldo.observacion().orElse(null));
        return de(saldo.periodoLaboralId()).orElseThrow();
    }
}
