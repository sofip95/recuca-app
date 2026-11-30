package co.recuca.firma.dominio;

import co.recuca.compartido.dominio.CuentaAccesoId;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * CU-122/123 en el dominio: sin base de datos y sin Spring. Lo que decide la
 * base (los CHECK de forma) se comprueba contra PostgreSQL real en la prueba
 * de integración; aquí se comprueban las transiciones, que la base no puede
 * expresar.
 */
@DisplayName("CU-122/123 · Solicitud de firma")
class SolicitudDeFirmaTest {

    private static final Instant AHORA = Instant.parse("2026-10-09T15:00:00Z");
    private static final CuentaAccesoId ANA = CuentaAccesoId.de(1);
    private static final CuentaAccesoId LUIS = CuentaAccesoId.de(2);

    private SolicitudDeFirma solicitudConDosFirmantes() {
        List<Firmante> firmantes = List.of(
                Firmante.nuevo(ANA, 1, AHORA),
                Firmante.nuevo(LUIS, 2, AHORA));
        return SolicitudDeFirma.enviada("AD_HOC", 1L, false, firmantes, AHORA, ANA, "doc-externo-1", null, null);
    }

    @Nested
    @DisplayName("CU-123 criterio 4 · marcar como firmada")
    class MarcarComoFirmada {

        @Test
        @DisplayName("falla si falta un firmante por firmar")
        void fallaConFirmantePendiente() {
            SolicitudDeFirma s = solicitudConDosFirmantes();
            s.firmantes().get(0).registrarFirma(evidencia());

            assertThatThrownBy(s::marcarComoFirmada)
                    .isInstanceOf(co.recuca.compartido.dominio.ReglaDeNegocioViolada.class)
                    .hasMessageContaining("No todos los firmantes");
        }

        @Test
        @DisplayName("tiene éxito cuando todos firmaron")
        void exitoCuandoTodosFirman() {
            SolicitudDeFirma s = solicitudConDosFirmantes();
            s.firmantes().get(0).registrarFirma(evidencia());
            s.firmantes().get(1).registrarFirma(evidencia());

            s.marcarComoFirmada();

            assertThat(s.estado()).isEqualTo(EstadoDeLaSolicitud.FIRMADO);
        }
    }

    @Nested
    @DisplayName("CU-123 FA-01 · rechazo")
    class Rechazo {

        @Test
        @DisplayName("conserva el motivo y no elimina la solicitud (RN-19)")
        void conservaMotivo() {
            SolicitudDeFirma s = solicitudConDosFirmantes();

            s.registrarRechazo(ANA, "El contrato tiene una cláusula que no acepto");

            assertThat(s.estado()).isEqualTo(EstadoDeLaSolicitud.RECHAZADO);
            assertThat(s.firmantes().get(0).motivoRechazo())
                    .contains("El contrato tiene una cláusula que no acepto");
            // La solicitud sigue siendo el mismo objeto consultable, no se borró.
            assertThat(s.firmantes()).hasSize(2);
        }
    }

    @Nested
    @DisplayName("RN-14 · cancelación por retiro")
    class CancelacionPorRetiro {

        @Test
        @DisplayName("cancela la solicitud completa y todo firmante aún pendiente")
        void cancelaTodoLoPendiente() {
            SolicitudDeFirma s = solicitudConDosFirmantes();

            s.cancelarPorRetiro();

            assertThat(s.estado()).isEqualTo(EstadoDeLaSolicitud.CANCELADA_POR_RETIRO);
            assertThat(s.firmantes()).allMatch(f -> f.estado() == EstadoIndividualDeFirma.CANCELADO);
        }

        @Test
        @DisplayName("no toca una solicitud que ya no está pendiente")
        void noTocaUnaSolicitudYaResuelta() {
            SolicitudDeFirma s = solicitudConDosFirmantes();
            s.firmantes().get(0).registrarFirma(evidencia());
            s.firmantes().get(1).registrarFirma(evidencia());
            s.marcarComoFirmada();

            s.cancelarPorRetiro();

            assertThat(s.estado()).isEqualTo(EstadoDeLaSolicitud.FIRMADO);
        }
    }

    @Nested
    @DisplayName("DEC-206 · copia propia del PDF firmado")
    class CopiaFirmada {

        private final co.recuca.compartido.dominio.ArchivoAlmacenado copia =
                new co.recuca.compartido.dominio.ArchivoAlmacenado("firma/x.pdf", "acuerdo-firmado.pdf", "PDF", 10,
                        "b".repeat(64));

        @Test
        @DisplayName("se adjunta una vez a una solicitud firmada")
        void unaVezSobreFirmada() {
            SolicitudDeFirma s = solicitudConDosFirmantes();
            s.firmantes().forEach(f -> f.registrarFirma(evidencia()));
            s.marcarComoFirmada();

            s.adjuntarCopiaFirmada(copia);

            assertThat(s.archivoFirmado()).contains(copia);
            assertThatThrownBy(() -> s.adjuntarCopiaFirmada(copia))
                    .isInstanceOf(co.recuca.compartido.dominio.ReglaDeNegocioViolada.class)
                    .hasMessageContaining("ya está guardada");
        }

        @Test
        @DisplayName("no se adjunta a una solicitud todavía pendiente")
        void noSobrePendiente() {
            SolicitudDeFirma s = solicitudConDosFirmantes();

            assertThatThrownBy(() -> s.adjuntarCopiaFirmada(copia))
                    .isInstanceOf(co.recuca.compartido.dominio.ReglaDeNegocioViolada.class)
                    .hasMessageContaining("Solo una solicitud firmada");
            assertThat(s.archivoFirmado()).isEmpty();
        }
    }

    @Test
    @DisplayName("no se puede construir sin firmantes")
    void sinFirmantes() {
        assertThatThrownBy(() -> SolicitudDeFirma.enviada("AD_HOC", 1L, false, List.of(), AHORA, ANA, "doc-1", null, null))
                .isInstanceOf(co.recuca.compartido.dominio.ReglaDeNegocioViolada.class);
    }

    private static EvidenciaDeFirma evidencia() {
        return new EvidenciaDeFirma("Ana Gómez, cc 1010101010", AHORA, "{\"ip\":\"127.0.0.1\"}",
                "a".repeat(64));
    }
}
