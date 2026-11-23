package co.recuca.capacitaciones.dominio;

import co.recuca.capacitaciones.dominio.Cuestionario.Opcion;
import co.recuca.capacitaciones.dominio.Cuestionario.Pregunta;
import co.recuca.capacitaciones.dominio.Cuestionario.PreguntaNueva;
import co.recuca.capacitaciones.dominio.EjecucionDelPlan.Periodo;
import co.recuca.compartido.dominio.EmpleadoId;
import co.recuca.compartido.dominio.ReglaDeNegocioViolada;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.YearMonth;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("M09 · reglas del dominio de capacitaciones")
class CapacitacionesDeM09Test {

    private static final ZoneId BOGOTA = ZoneId.of("America/Bogota");
    private static final VentanaHoraria DE_8_A_10 = new VentanaHoraria(LocalTime.of(8, 0), LocalTime.of(10, 0));

    @Nested
    @DisplayName("CU-071 · programar")
    class Programar {

        @Test
        @DisplayName("FE-02 · una ventana que termina antes de comenzar se rechaza")
        void ventanaIncoherente() {
            assertThatThrownBy(() -> new VentanaHoraria(LocalTime.of(10, 0), LocalTime.of(8, 0)))
                    .isInstanceOf(ReglaDeNegocioViolada.class).hasMessageContaining("termina antes de comenzar");
            assertThatThrownBy(() -> new VentanaHoraria(LocalTime.of(8, 0), LocalTime.of(8, 0)))
                    .isInstanceOf(ReglaDeNegocioViolada.class);
        }

        @Test
        @DisplayName("criterio 1 · el público por cargo, por área o por empleados exige al menos uno")
        void publicoIncompleto() {
            assertThatThrownBy(() -> new PublicoObjetivo(TipoDePublico.POR_CARGO, Set.of(), null, null))
                    .isInstanceOf(ReglaDeNegocioViolada.class);
            assertThatThrownBy(() -> new PublicoObjetivo(TipoDePublico.POR_AREA, null, Set.of("  "), null))
                    .isInstanceOf(ReglaDeNegocioViolada.class);
            assertThatThrownBy(() -> new PublicoObjetivo(TipoDePublico.EMPLEADOS_ESPECIFICOS, null, null, Set.of()))
                    .isInstanceOf(ReglaDeNegocioViolada.class);
            PublicoObjetivo p = new PublicoObjetivo(TipoDePublico.POR_AREA, Set.of(5L), Set.of(" Producción "),
                    Set.of(EmpleadoId.de(3)));
            assertThat(p.areas()).containsExactly("Producción");
            assertThat(p.cargoIds()).as("lo que no es del criterio se descarta").isEmpty();
            assertThat(p.empleados()).isEmpty();
        }
    }

    @Nested
    @DisplayName("CU-073 · la sesión y su QR")
    class Sesion {

        private final SesionDeActividad marzo = new SesionDeActividad(7L, 1L, 2026, 3, null, null, null, false,
                EstadoDeSesion.PROGRAMADA, null);

        @Test
        @DisplayName("fijar la fecha con la ventana aún abierta genera el QR")
        void fechaFuturaGeneraQr() {
            Instant ahora = LocalDate.of(2026, 3, 1).atStartOfDay(BOGOTA).toInstant();
            SesionDeActividad s = marzo.conFecha(LocalDate.of(2026, 3, 10), DE_8_A_10, BOGOTA, ahora, () -> "abc");
            assertThat(s.codigoQr()).isEqualTo("abc");
            assertThat(s.tieneQrVigente()).isTrue();
            assertThat(s.ventana().estadoEn(LocalDate.of(2026, 3, 10).atTime(9, 0).atZone(BOGOTA).toInstant()))
                    .isEqualTo(EstadoDeVentana.VIGENTE);
            assertThat(s.ventana().estadoEn(LocalDate.of(2026, 3, 10).atTime(10, 1).atZone(BOGOTA).toInstant()))
                    .isEqualTo(EstadoDeVentana.CERRADA);
        }

        @Test
        @DisplayName("CU-071 FE-03 · una sesión ya realizada queda sin QR")
        void fechaPasadaSinQr() {
            Instant ahora = LocalDate.of(2026, 4, 1).atStartOfDay(BOGOTA).toInstant();
            SesionDeActividad s = marzo.conFecha(LocalDate.of(2026, 3, 10), DE_8_A_10, BOGOTA, ahora, () -> "abc");
            assertThat(s.codigoQr()).isNull();
            assertThatThrownBy(() -> s.conQrRegenerado("nuevo", ahora)).isInstanceOf(ReglaDeNegocioViolada.class)
                    .hasMessageContaining("ya cerró");
        }

        @Test
        @DisplayName("la fecha tiene que caer en el mes programado")
        void fechaFueraDelMes() {
            assertThatThrownBy(() -> marzo.conFecha(LocalDate.of(2026, 4, 2), DE_8_A_10, BOGOTA, Instant.EPOCH,
                    () -> "x")).isInstanceOf(ReglaDeNegocioViolada.class).hasMessageContaining("mes programado");
        }

        @Test
        @DisplayName("FA-01 · regenerar reemplaza el código; cambiar la fecha lo conserva")
        void regenerar() {
            Instant ahora = LocalDate.of(2026, 3, 1).atStartOfDay(BOGOTA).toInstant();
            SesionDeActividad s = marzo.conFecha(LocalDate.of(2026, 3, 10), DE_8_A_10, BOGOTA, ahora, () -> "uno");
            assertThat(s.conFecha(LocalDate.of(2026, 3, 12), DE_8_A_10, BOGOTA, ahora, () -> "dos").codigoQr())
                    .isEqualTo("uno");
            assertThat(s.conQrRegenerado("dos", ahora).codigoQr()).isEqualTo("dos");
        }

        @Test
        @DisplayName("CU-071 FA-02 · una sesión ejecutada no se cancela")
        void ejecutadaNoSeCancela() {
            assertThatThrownBy(() -> marzo.ejecutada().cancelada()).isInstanceOf(ReglaDeNegocioViolada.class);
            assertThat(marzo.cancelada().estado()).isEqualTo(EstadoDeSesion.CANCELADA);
        }
    }

    @Nested
    @DisplayName("CU-076 y CU-077 · cuestionario")
    class Quiz {

        @Test
        @DisplayName("FE-02 · sin preguntas no se guarda")
        void sinPreguntas() {
            assertThatThrownBy(() -> Cuestionario.nuevaVersion(1L, null, 1, null, List.of(), Instant.EPOCH))
                    .isInstanceOf(ReglaDeNegocioViolada.class).hasMessageContaining("al menos una pregunta");
        }

        @Test
        @DisplayName("criterio 2 · al menos dos opciones y una respuesta correcta (FE-01)")
        void preguntaInvalida() {
            assertThatThrownBy(() -> Cuestionario.nuevaVersion(1L, null, 1, null,
                    List.of(new PreguntaNueva("¿Uno?", List.of("Sí"), 0)), Instant.EPOCH))
                    .hasMessageContaining("dos opciones");
            assertThatThrownBy(() -> Cuestionario.nuevaVersion(1L, null, 1, null,
                    List.of(new PreguntaNueva("¿Uno?", List.of("Sí", "No"), null)), Instant.EPOCH))
                    .hasMessageContaining("respuesta correcta");
        }

        private Cuestionario conIds(BigDecimal minimo) {
            return new Cuestionario(10L, 1L, null, 2, minimo, true, Instant.EPOCH, List.of(
                    new Pregunta(100L, "¿A?", 1, List.of(new Opcion(1000L, "a", true, 1), new Opcion(1001L, "b", false, 2))),
                    new Pregunta(101L, "¿B?", 2, List.of(new Opcion(1010L, "a", false, 1), new Opcion(1011L, "b", true, 2))),
                    new Pregunta(102L, "¿C?", 3, List.of(new Opcion(1020L, "a", true, 1), new Opcion(1021L, "b", false, 2)))));
        }

        @Test
        @DisplayName("paso 4 · puntaje sobre cien; frente al mínimo solo si hay mínimo (FA-02)")
        void calificar() {
            Cuestionario c = conIds(new BigDecimal("70"));
            Cuestionario.Calificacion r = c.calificar(Map.of(100L, 1000L, 101L, 1011L, 102L, 1021L));
            assertThat(r.puntaje()).isEqualByComparingTo("66.67");
            assertThat(r.apruebaMinimo()).isFalse();
            assertThat(conIds(null).calificar(Map.of(100L, 1000L, 101L, 1011L, 102L, 1020L)).apruebaMinimo()).isNull();
        }

        @Test
        @DisplayName("FE-01 · preguntas sin responder, u opciones que no son de la pregunta, se señalan")
        void sinResponder() {
            Cuestionario c = conIds(null);
            assertThatThrownBy(() -> c.calificar(Map.of(100L, 1000L, 101L, 1000L)))
                    .isInstanceOfSatisfying(Cuestionario.PreguntasSinResponder.class,
                            e -> assertThat(e.preguntas()).containsExactly(101L, 102L));
        }
    }

    @Nested
    @DisplayName("CU-083 · ejecución del plan (DEC-205)")
    class Ejecucion {

        private SesionDeActividad sesion(int mes, EstadoDeSesion estado) {
            return new SesionDeActividad((long) mes, 1L, 2026, mes, null, null, null, false, estado, null);
        }

        @Test
        @DisplayName("ejecutadas sobre programadas del periodo; vencidas aparte; canceladas no cuentan")
        void porcentaje() {
            List<SesionDeActividad> s = List.of(sesion(1, EstadoDeSesion.EJECUTADA), sesion(2, EstadoDeSesion.PROGRAMADA),
                    sesion(3, EstadoDeSesion.CANCELADA), sesion(11, EstadoDeSesion.PROGRAMADA));
            EjecucionDelPlan e = EjecucionDelPlan.calcular(s, Periodo.anio(2026), YearMonth.of(2026, 3));
            assertThat(e.programadas()).isEqualTo(3);
            assertThat(e.ejecutadas()).isEqualTo(1);
            assertThat(e.vencidasSinEjecutar()).isEqualTo(1);
            assertThat(e.pendientes()).isEqualTo(1);
            assertThat(e.porcentaje()).hasValueSatisfying(p -> assertThat(p).isEqualByComparingTo("33.3"));

            EjecucionDelPlan primerTrimestre = EjecucionDelPlan.calcular(s, Periodo.trimestre(2026, 1),
                    YearMonth.of(2026, 3));
            assertThat(primerTrimestre.programadas()).isEqualTo(2);
            assertThat(primerTrimestre.porcentaje()).hasValueSatisfying(p -> assertThat(p).isEqualByComparingTo("50.0"));
        }

        @Test
        @DisplayName("FE-01 · sin sesiones en el periodo no hay porcentaje (no cero)")
        void sinDenominador() {
            assertThat(EjecucionDelPlan.calcular(List.of(), Periodo.mes(2026, 5), YearMonth.of(2026, 3)).porcentaje())
                    .isEmpty();
        }

        @Test
        @DisplayName("el estado de la actividad resume el de sus sesiones")
        void estadoDeLaActividad() {
            assertThat(Actividad.derivarEstado(List.of(sesion(1, EstadoDeSesion.EJECUTADA),
                    sesion(2, EstadoDeSesion.CANCELADA)), YearMonth.of(2026, 6))).isEqualTo(EstadoDeActividad.EJECUTADA);
            assertThat(Actividad.derivarEstado(List.of(sesion(1, EstadoDeSesion.EJECUTADA),
                    sesion(2, EstadoDeSesion.PROGRAMADA)), YearMonth.of(2026, 6)))
                    .isEqualTo(EstadoDeActividad.VENCIDA_SIN_EJECUTAR);
            assertThat(Actividad.derivarEstado(List.of(sesion(9, EstadoDeSesion.PROGRAMADA)), YearMonth.of(2026, 6)))
                    .isEqualTo(EstadoDeActividad.PROGRAMADA);
        }
    }
}
