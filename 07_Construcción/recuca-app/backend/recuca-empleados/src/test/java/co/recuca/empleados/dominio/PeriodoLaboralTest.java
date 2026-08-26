package co.recuca.empleados.dominio;

import co.recuca.compartido.dominio.EmpleadoId;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * El ciclo de vida del vínculo laboral (DEC-023, DEC-076, RN-13).
 *
 * <p>Estas pruebas cubren lo que la base <b>no</b> vigila.
 * {@code uq_periodo_uno_vigente} garantiza a lo sumo un periodo vigente por
 * empleado; que exista al menos uno, que se cierre con motivo y que un periodo
 * cerrado no se reabra son reglas del dominio y no hay restricción que las
 * sostenga.</p>
 */
@DisplayName("RF-EMP-12 · Ciclo de vida del periodo laboral")
class PeriodoLaboralTest {

    private static final EmpleadoId EMPLEADO = EmpleadoId.de(1);
    private static final LocalDate INGRESO = LocalDate.of(2026, 1, 15);

    @Test
    @DisplayName("DEC-076 · CU-007 abre el vínculo número 1, vigente y con fecha de ingreso")
    void elPrimerVinculo() {
        PeriodoLaboral p = PeriodoLaboral.primero(EMPLEADO, INGRESO);

        assertThat(p.numeroVinculo()).isEqualTo(1);
        assertThat(p.fechaInicio()).isEqualTo(INGRESO);
        assertThat(p.estaVigente()).isTrue();
        assertThat(p.fechaRetiro()).isEmpty();
        assertThat(p.motivoRetiro()).isEmpty();
    }

    @Test
    @DisplayName("CU-017 · cerrarlo exige fecha y motivo, y los conserva")
    void cerrarElVinculo() {
        PeriodoLaboral p = PeriodoLaboral.primero(EMPLEADO, INGRESO);

        p.cerrar(LocalDate.of(2026, 8, 24), MotivoDeRetiro.RENUNCIA, "Carta radicada el 20 de agosto");

        assertThat(p.estado()).isEqualTo(EstadoDelPeriodo.CERRADO);
        assertThat(p.fechaRetiro()).contains(LocalDate.of(2026, 8, 24));
        assertThat(p.motivoRetiro()).contains(MotivoDeRetiro.RENUNCIA);
        assertThat(p.observacionesRetiro()).contains("Carta radicada el 20 de agosto");
    }

    @Test
    @DisplayName("CU-017 FE-02 · la fecha de retiro no puede ser anterior a la de ingreso")
    void retiroAnteriorAlIngreso() {
        PeriodoLaboral p = PeriodoLaboral.primero(EMPLEADO, INGRESO);

        assertThatThrownBy(() -> p.cerrar(INGRESO.minusDays(1), MotivoDeRetiro.DESPIDO, null))
                .hasMessageContaining("anterior a la de ingreso");

        // Y el intento fallido no dejó el periodo a medio cerrar.
        assertThat(p.estaVigente()).isTrue();
    }

    @Test
    @DisplayName("RN-13 · un periodo cerrado no se reabre en ninguna circunstancia")
    void unPeriodoCerradoNoSeReabre() {
        PeriodoLaboral p = PeriodoLaboral.primero(EMPLEADO, INGRESO);
        p.cerrar(LocalDate.of(2026, 8, 24), MotivoDeRetiro.FIN_DE_CONTRATO, null);

        // No hay método que lo reabra —eso lo garantiza la compilación—; lo que sí
        // hay que impedir es cerrarlo dos veces con otra fecha, que reescribiría
        // la historia del vínculo.
        assertThatThrownBy(() -> p.cerrar(LocalDate.of(2026, 9, 1), MotivoDeRetiro.RENUNCIA, null))
                .hasMessageContaining("no se reabre");
        assertThat(p.fechaRetiro()).contains(LocalDate.of(2026, 8, 24));
        assertThat(p.motivoRetiro()).contains(MotivoDeRetiro.FIN_DE_CONTRATO);
    }

    @Test
    @DisplayName("CU-127 · el reingreso abre el consecutivo siguiente, no revive el anterior")
    void elReingresoAbreOtroVinculo() {
        PeriodoLaboral primero = PeriodoLaboral.primero(EMPLEADO, INGRESO);
        primero.cerrar(LocalDate.of(2026, 6, 30), MotivoDeRetiro.RENUNCIA, null);

        PeriodoLaboral segundo = PeriodoLaboral.abrir(EMPLEADO, 2, LocalDate.of(2026, 8, 1));

        assertThat(segundo.numeroVinculo()).isEqualTo(2);
        assertThat(segundo.estaVigente()).isTrue();
        assertThat(primero.estado()).isEqualTo(EstadoDelPeriodo.CERRADO);   // sigue cerrado
    }

    @Test
    @DisplayName("el número de vínculo empieza en 1")
    void numeroDeVinculoValido() {
        assertThatThrownBy(() -> PeriodoLaboral.abrir(EMPLEADO, 0, INGRESO))
                .hasMessageContaining("empieza en 1");
    }
}
