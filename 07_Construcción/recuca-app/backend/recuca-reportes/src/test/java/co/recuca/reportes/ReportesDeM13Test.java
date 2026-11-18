package co.recuca.reportes;

import co.recuca.compartido.dominio.RecursoNoEncontrado;
import co.recuca.compartido.dominio.ReglaDeNegocioViolada;
import co.recuca.reportes.aplicacion.casodeuso.ConsultarDetalleDeNovedadDelReporte;
import co.recuca.reportes.aplicacion.casodeuso.GenerarReporteDeAsistencia;
import co.recuca.reportes.aplicacion.casodeuso.GenerarReporteDeAusentismos;
import co.recuca.reportes.aplicacion.puerto.LecturaDeAsistencia;
import co.recuca.reportes.aplicacion.puerto.LecturaDeAusentismos;
import co.recuca.reportes.aplicacion.puerto.LecturaDeAusentismos.FilaDeAusentismo;
import co.recuca.reportes.dominio.RangoDelReporte;
import co.recuca.reportes.dominio.TiposDeNovedad;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** M13 · CU-116 y CU-117 sin base de datos: las reglas del rango y la aritmética de los totales (DEC-204). */
@DisplayName("M13 · reportes de asistencia y de ausentismos")
class ReportesDeM13Test {

    private static final LocalDate ENERO_1 = LocalDate.of(2026, 1, 1);

    @Nested
    @DisplayName("El rango del reporte")
    class Rango {

        @Test
        @DisplayName("cuenta los dos extremos")
        void cuentaLosDosExtremos() {
            assertThat(RangoDelReporte.de(ENERO_1, ENERO_1).dias()).isEqualTo(1);
            assertThat(RangoDelReporte.de(ENERO_1, LocalDate.of(2026, 1, 31)).dias()).isEqualTo(31);
        }

        @Test
        @DisplayName("rechaza un rango invertido, incompleto o de más de 366 días")
        void rechazaLoInvalido() {
            assertThatThrownBy(() -> RangoDelReporte.de(LocalDate.of(2026, 2, 1), ENERO_1))
                    .isInstanceOf(ReglaDeNegocioViolada.class).hasMessageContaining("anterior");
            assertThatThrownBy(() -> RangoDelReporte.de(null, ENERO_1)).isInstanceOf(ReglaDeNegocioViolada.class);
            assertThatThrownBy(() -> RangoDelReporte.de(ENERO_1, ENERO_1.plusDays(366)))
                    .isInstanceOf(ReglaDeNegocioViolada.class).hasMessageContaining("366");
            // Un año bisiesto completo cabe: es el reporte anual del SG-SST.
            assertThat(RangoDelReporte.de(LocalDate.of(2028, 1, 1), LocalDate.of(2028, 12, 31)).dias()).isEqualTo(366);
        }
    }

    @Nested
    @DisplayName("CU-117 · ausentismos por periodo")
    class Ausentismos {

        private final List<LecturaDeAusentismos.Filtro> filtrosRecibidos = new ArrayList<>();
        private List<FilaDeAusentismo> filas = List.of();

        private final LecturaDeAusentismos lectura = new LecturaDeAusentismos() {
            @Override
            public List<FilaDeAusentismo> novedadesDelPeriodo(Filtro filtro) {
                filtrosRecibidos.add(filtro);
                return filas;
            }

            @Override
            public Optional<DetalleDeNovedad> detalle(long novedadId) {
                return Optional.empty();
            }
        };

        private GenerarReporteDeAusentismos.Peticion peticion(String tipo, boolean causaMedica) {
            return new GenerarReporteDeAusentismos.Peticion(ENERO_1, LocalDate.of(2026, 1, 31), tipo, causaMedica,
                    null, null, null, null, false);
        }

        @Test
        @DisplayName("criterio 2 · los totales son la suma exacta de lo digitado, solo de las aprobadas")
        void totalesSumanLoDigitado() {
            filas = List.of(
                    fila(1, "VACACIONES", "APROBADA", "5", "7"),
                    fila(2, "INCAPACIDAD_DE_ORIGEN_COMUN", "APROBADA", "2.5", "3"),
                    fila(3, "VACACIONES", "APROBADA", "1", "1"),
                    fila(4, "PERMISO", "PENDIENTE", null, null),
                    fila(5, "PERMISO", "RECHAZADA", null, null));

            var r = new GenerarReporteDeAusentismos(lectura).ejecutar(peticion(null, false));

            assertThat(r.sinNovedades()).isFalse();
            assertThat(r.filas()).hasSize(5);
            assertThat(r.totales().novedades()).isEqualTo(5);
            assertThat(r.totales().aprobadas()).isEqualTo(3);
            assertThat(r.totales().diasHabiles()).isEqualByComparingTo("8.5");
            assertThat(r.totales().diasTotales()).isEqualByComparingTo("11");

            // FA-02 · de más a menos días, con su porcentaje.
            assertThat(r.totalesPorTipo()).extracting(GenerarReporteDeAusentismos.TotalPorTipo::tipo)
                    .containsExactly("VACACIONES", "INCAPACIDAD_DE_ORIGEN_COMUN");
            var vacaciones = r.totalesPorTipo().getFirst();
            assertThat(vacaciones.cantidad()).isEqualTo(2);
            assertThat(vacaciones.diasTotales()).isEqualByComparingTo("8");
            assertThat(vacaciones.porcentajeDeDias()).isEqualByComparingTo("72.7");
            assertThat(vacaciones.causaMedica()).isFalse();
            assertThat(r.totalesPorTipo().get(1).causaMedica()).isTrue();
        }

        @Test
        @DisplayName("FA-01 · solo causa médica pide exactamente los tres tipos de origen médico")
        void soloCausaMedica() {
            new GenerarReporteDeAusentismos(lectura).ejecutar(peticion(null, true));
            assertThat(filtrosRecibidos.getFirst().tipos()).isEqualTo(TiposDeNovedad.CAUSA_MEDICA);
        }

        @Test
        @DisplayName("FA-01 con un tipo que no es médico: ninguna fila, sin consultar")
        void causaMedicaYTipoNoMedico() {
            var r = new GenerarReporteDeAusentismos(lectura).ejecutar(peticion("VACACIONES", true));
            assertThat(r.sinNovedades()).isTrue();
            assertThat(filtrosRecibidos).isEmpty();
        }

        @Test
        @DisplayName("FE-01 · periodo sin novedades: se marca para que la pantalla lo diga")
        void periodoSinNovedades() {
            var r = new GenerarReporteDeAusentismos(lectura).ejecutar(peticion(null, false));
            assertThat(r.sinNovedades()).isTrue();
            assertThat(r.totales().diasTotales()).isEqualByComparingTo("0");
            assertThat(r.totalesPorTipo()).isEmpty();
        }

        @Test
        @DisplayName("un tipo o estado inexistente es un error, no un reporte vacío")
        void filtrosInexistentes() {
            var caso = new GenerarReporteDeAusentismos(lectura);
            assertThatThrownBy(() -> caso.ejecutar(peticion("VACACIONE", false)))
                    .isInstanceOf(ReglaDeNegocioViolada.class);
            assertThatThrownBy(() -> caso.ejecutar(new GenerarReporteDeAusentismos.Peticion(ENERO_1, ENERO_1,
                    null, false, "BORRADA", null, null, null, false))).isInstanceOf(ReglaDeNegocioViolada.class);
        }

        @Test
        @DisplayName("paso 5 · una novedad que no existe responde no encontrado")
        void detalleInexistente() {
            assertThatThrownBy(() -> new ConsultarDetalleDeNovedadDelReporte(lectura).ejecutar(99))
                    .isInstanceOf(RecursoNoEncontrado.class);
        }

        private FilaDeAusentismo fila(long id, String tipo, String estado, String habiles, String totales) {
            return new FilaDeAusentismo(id, 10, "Ana Prueba", "123", "Auxiliar", "Administración", tipo, ENERO_1,
                    ENERO_1.plusDays(2), habiles == null ? null : new BigDecimal(habiles),
                    totales == null ? null : new BigDecimal(totales), estado, true, false, true);
        }
    }

    @Nested
    @DisplayName("CU-116 · asistencia y novedades")
    class Asistencia {

        private final LecturaDeAsistencia lectura = new LecturaDeAsistencia() {
            @Override
            public List<EmpleadoDelReporte> empleadosActivos(Long cargoId, String area) {
                return List.of(
                        new EmpleadoDelReporte(1, "Ana", "111", 7L, "Auxiliar", "Administración"),
                        new EmpleadoDelReporte(2, "Beto", "222", 7L, "Auxiliar", "Administración"),
                        new EmpleadoDelReporte(3, "Ciro", "333", null, null, null));
            }

            @Override
            public Map<Long, Long> diasConMarcacion(RangoDelReporte rango) {
                return Map.of(1L, 18L, 2L, 3L);
            }

            @Override
            public Map<Long, Long> diasCubiertosPorNovedades(RangoDelReporte rango) {
                return Map.of(1L, 2L, 2L, 5L);
            }

            @Override
            public Map<Long, Map<String, Long>> diasCubiertosPorTipo(RangoDelReporte rango) {
                return Map.of(1L, Map.of("PERMISO", 2L),
                        2L, Map.of("VACACIONES", 4L, "PERMISO", 1L, "ENFERMEDAD_LABORAL", 0L));
            }
        };

        @Test
        @DisplayName("una fila por empleado activo; FE-01 los que no tienen nada quedan en cero")
        void filasPorEmpleado() {
            var r = new GenerarReporteDeAsistencia(lectura).ejecutar(ENERO_1, LocalDate.of(2026, 1, 31), null, null);

            assertThat(r.filas()).hasSize(3);
            var ciro = r.filas().get(2);
            assertThat(ciro.diasConMarcacion()).isZero();
            assertThat(ciro.diasCubiertosPorNovedades()).isZero();
            assertThat(ciro.diasPorTipo()).isEmpty();
            // El desglose va en el orden del catálogo y sin los tipos en cero.
            assertThat(r.filas().get(1).diasPorTipo()).containsExactly(
                    Map.entry("VACACIONES", 4L), Map.entry("PERMISO", 1L));
        }

        @Test
        @DisplayName("FA-01 · totales por cargo, con «Sin cargo» para quien no tiene")
        void totalesPorCargo() {
            var r = new GenerarReporteDeAsistencia(lectura).ejecutar(ENERO_1, LocalDate.of(2026, 1, 31), null, null);

            assertThat(r.totalesPorCargo()).extracting(GenerarReporteDeAsistencia.TotalPorCargo::cargo)
                    .containsExactly("Auxiliar", "Sin cargo");
            var auxiliar = r.totalesPorCargo().getFirst();
            assertThat(auxiliar.empleados()).isEqualTo(2);
            assertThat(auxiliar.diasConMarcacion()).isEqualTo(21);
            assertThat(auxiliar.diasCubiertosPorNovedades()).isEqualTo(7);
            assertThat(auxiliar.diasPorTipo()).containsExactly(Map.entry("VACACIONES", 4L), Map.entry("PERMISO", 3L));
        }
    }
}
