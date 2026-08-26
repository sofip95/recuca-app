package co.recuca.empleados.dominio;

import co.recuca.compartido.dominio.EmpleadoId;
import co.recuca.compartido.dominio.PeriodoLaboralId;
import co.recuca.compartido.dominio.ReglaDeNegocioViolada;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * RN-02 · el agregado de la solicitud de actualización (CU-011 a CU-014).
 *
 * <p>Lo que se prueba aquí es la máquina de estados, que es donde vive RN-02: sin
 * una solicitud vigente no hay habilitación posible, y una vez atendida deja de
 * haberla. Nada de esto necesita base de datos, y por eso está en el módulo de
 * dominio y no en las pruebas de integración.</p>
 */
@DisplayName("RN-02 · Solicitud de actualización de datos")
class SolicitudDeActualizacionTest {

    private static final EmpleadoId EMPLEADO = EmpleadoId.de(7L);
    private static final PeriodoLaboralId PERIODO = PeriodoLaboralId.de(3L);
    private static final Instant AHORA = Instant.parse("2026-08-26T14:00:00Z");
    private static final Instant DESPUES = Instant.parse("2026-08-27T09:00:00Z");

    private static SolicitudDeActualizacion delAdministrador(String... campos) {
        return SolicitudDeActualizacion.generadaPorElAdministrador(
                EMPLEADO, PERIODO, List.of(campos), "Actualice sus datos de contacto", AHORA);
    }

    private static SolicitudDeActualizacion delEmpleado(String... campos) {
        return SolicitudDeActualizacion.iniciadaPorElEmpleado(
                EMPLEADO, PERIODO, List.of(campos), "Cambié de celular", AHORA);
    }

    @Nested
    @DisplayName("CU-011 y CU-012 · el estado inicial depende de quién la creó")
    class EstadoInicial {

        @Test
        @DisplayName("CU-011 paso 4 · la del administrador nace vigente y habilita ya")
        void laDelAdministradorNaceVigente() {
            SolicitudDeActualizacion s = delAdministrador("celular", "eps");

            assertThat(s.estado()).isEqualTo(EstadoDeSolicitud.VIGENTE);
            assertThat(s.origen()).isEqualTo(OrigenDeSolicitud.ADMINISTRADOR);
            assertThat(s.estaVigente()).isTrue();
            assertThat(s.habilita("celular")).isTrue();
            assertThat(s.resueltaEn()).isEmpty();      // no hubo nada que resolver
        }

        @Test
        @DisplayName("CU-012 criterio 1 · la del empleado nace pendiente y NO habilita nada")
        void laDelEmpleadoNacePendienteYNoHabilita() {
            SolicitudDeActualizacion s = delEmpleado("celular");

            assertThat(s.estado()).isEqualTo(EstadoDeSolicitud.PENDIENTE_DE_APROBACION);
            assertThat(s.origen()).isEqualTo(OrigenDeSolicitud.EMPLEADO);
            // Es el criterio entero: crear la solicitud no habilita la edición.
            assertThat(s.estaVigente()).isFalse();
            assertThat(s.habilita("celular")).isFalse();
        }

        @Test
        @DisplayName("CU-012 paso 3 · el motivo del empleado es obligatorio")
        void elEmpleadoDebeExplicarElMotivo() {
            assertThatThrownBy(() -> SolicitudDeActualizacion.iniciadaPorElEmpleado(
                    EMPLEADO, PERIODO, List.of("celular"), "   ", AHORA))
                    .isInstanceOf(ReglaDeNegocioViolada.class)
                    .hasMessageContaining("motivo");
        }

        @Test
        @DisplayName("Una solicitud sin campos no habilitaría nunca nada, y se rechaza")
        void sinCamposNoHaySolicitud() {
            assertThatThrownBy(() -> delAdministrador())
                    .isInstanceOf(ReglaDeNegocioViolada.class)
                    .hasMessageContaining("al menos un campo");
        }

        @Test
        @DisplayName("Los campos repetidos se unifican: habilitar dos veces lo mismo es habilitarlo")
        void losCamposRepetidosNoSeDuplican() {
            SolicitudDeActualizacion s = delAdministrador("celular", "celular", "eps");
            assertThat(s.campos()).isEqualTo(Set.of("celular", "eps"));
        }
    }

    @Nested
    @DisplayName("CU-013 · resolver")
    class Resolver {

        @Test
        @DisplayName("Paso 3 · aprobada, pasa a vigente y desde ese momento habilita")
        void aprobarHabilita() {
            SolicitudDeActualizacion s = delEmpleado("celular");
            s.aprobar(DESPUES);

            assertThat(s.estado()).isEqualTo(EstadoDeSolicitud.VIGENTE);
            assertThat(s.habilita("celular")).isTrue();
            assertThat(s.resueltaEn()).contains(DESPUES);
        }

        @Test
        @DisplayName("Criterio 2 · el rechazo conserva su motivo y sigue consultable")
        void elRechazoConservaSuMotivo() {
            SolicitudDeActualizacion s = delEmpleado("celular");
            s.rechazar("El dato ya figura correcto en la ficha", DESPUES);

            assertThat(s.estado()).isEqualTo(EstadoDeSolicitud.RECHAZADA);
            assertThat(s.motivoResolucion()).contains("El dato ya figura correcto en la ficha");
            assertThat(s.habilita("celular")).isFalse();
            // Criterio 3: no se elimina. Sigue siendo un objeto con todos sus datos.
            assertThat(s.campos()).containsExactly("celular");
            assertThat(s.motivoEmpleado()).contains("Cambié de celular");
        }

        @Test
        @DisplayName("Un rechazo sin motivo deja al empleado sin saber qué corregir")
        void elRechazoExigeMotivo() {
            SolicitudDeActualizacion s = delEmpleado("celular");
            assertThatThrownBy(() -> s.rechazar(null, DESPUES))
                    .isInstanceOf(ReglaDeNegocioViolada.class);
            // Y no se quedó a medias: sigue pendiente.
            assertThat(s.estado()).isEqualTo(EstadoDeSolicitud.PENDIENTE_DE_APROBACION);
        }

        @Test
        @DisplayName("La del administrador ya está resuelta: no se aprueba otra vez")
        void loQueNaceVigenteNoSeAprueba() {
            SolicitudDeActualizacion s = delAdministrador("celular");
            assertThatThrownBy(() -> s.aprobar(DESPUES))
                    .isInstanceOf(ReglaDeNegocioViolada.class)
                    .hasMessageContaining("VIGENTE");
        }

        @Test
        @DisplayName("FE-01 · una cancelada por retiro no admite resolución, y el mensaje lo dice")
        void laCanceladaPorRetiroNoSeResuelve() {
            SolicitudDeActualizacion s = SolicitudDeActualizacion.rehidratar(
                    SolicitudId.de(1L), EMPLEADO, PERIODO, OrigenDeSolicitud.EMPLEADO,
                    EstadoDeSolicitud.CANCELADA_POR_RETIRO, List.of("celular"),
                    null, "Cambié de celular", "Cancelada por el retiro", AHORA, DESPUES, null);

            assertThatThrownBy(() -> s.aprobar(DESPUES))
                    .isInstanceOf(ReglaDeNegocioViolada.class)
                    .hasMessageContaining("CANCELADA_POR_RETIRO");
        }
    }

    @Nested
    @DisplayName("CU-014 · la llave se consume")
    class Atender {

        @Test
        @DisplayName("Criterio 4 · atendida, deja de habilitar nuevas ediciones")
        void atenderConsumeLaSolicitud() {
            SolicitudDeActualizacion s = delAdministrador("celular");
            assertThat(s.habilita("celular")).isTrue();

            s.atender(DESPUES);

            assertThat(s.estado()).isEqualTo(EstadoDeSolicitud.ATENDIDA);
            assertThat(s.atendidaEn()).contains(DESPUES);
            assertThat(s.habilita("celular")).isFalse();
            assertThatThrownBy(() -> s.atender(DESPUES))
                    .isInstanceOf(ReglaDeNegocioViolada.class);
        }

        @Test
        @DisplayName("FE-01 · una pendiente de aprobación no puede atenderse")
        void laPendienteNoSeAtiende() {
            SolicitudDeActualizacion s = delEmpleado("celular");
            assertThatThrownBy(() -> s.atender(DESPUES))
                    .isInstanceOf(ReglaDeNegocioViolada.class)
                    .hasMessageContaining("PENDIENTE_DE_APROBACION");
        }

        @Test
        @DisplayName("FE-02 · los campos modificados fuera del alcance se nombran uno a uno")
        void fueraDeAlcanceDevuelveLosCamposIntrusos() {
            SolicitudDeActualizacion s = delAdministrador("celular", "eps");

            assertThat(s.fueraDeAlcance(List.of("celular"))).isEmpty();
            assertThat(s.fueraDeAlcance(List.of("celular", "salario_base", "nombres")))
                    .containsExactly("nombres", "salario_base");
        }
    }

    @Nested
    @DisplayName("CU-011 FE-01 · el solapamiento con otra solicitud")
    class Solapamiento {

        @Test
        @DisplayName("Comparte campo con la nueva: hay conflicto")
        void detectaElCampoCompartido() {
            SolicitudDeActualizacion enCurso = delAdministrador("celular", "eps");

            assertThat(enCurso.seSolapaCon(List.of("eps"))).isTrue();
            assertThat(enCurso.seSolapaCon(List.of("arl", "celular"))).isTrue();
        }

        @Test
        @DisplayName("Sin campos comunes no hay conflicto: dos solicitudes disjuntas conviven")
        void sinCamposComunesNoHayConflicto() {
            SolicitudDeActualizacion enCurso = delAdministrador("celular");
            assertThat(enCurso.seSolapaCon(List.of("eps", "arl"))).isFalse();
        }
    }
}
