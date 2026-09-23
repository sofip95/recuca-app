package co.recuca.novedades.aplicacion.puerto;

import co.recuca.compartido.dominio.PeriodoLaboralId;
import co.recuca.novedades.dominio.SaldoDeVacaciones;

import java.util.Optional;

/** Puerto de persistencia de {@link SaldoDeVacaciones} ({@code novedades.saldo_vacaciones}). */
public interface SaldoDeVacacionesRepositorio {

    /** El saldo del periodo laboral, si ya tiene fila (CU-045: nace en cero al pedirse por primera vez). */
    Optional<SaldoDeVacaciones> de(PeriodoLaboralId periodoLaboralId);

    SaldoDeVacaciones guardar(SaldoDeVacaciones saldo);
}
