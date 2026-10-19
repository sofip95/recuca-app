package co.recuca.firma.dominio;

import co.recuca.compartido.dominio.CuentaAccesoId;
import co.recuca.compartido.dominio.ReglaDeNegocioViolada;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** INV-FIR-11/INV-FTE-01/02 en el dominio: la evidencia, una vez escrita, es inmutable. */
@DisplayName("Firmante · INV-FIR-11")
class FirmanteTest {

    private static final Instant AHORA = Instant.parse("2026-10-09T15:00:00Z");

    @Test
    @DisplayName("nace pendiente, sin evidencia ni rechazo")
    void naceComoPendiente() {
        Firmante f = Firmante.nuevo(CuentaAccesoId.de(1), 1, AHORA);

        assertThat(f.estado()).isEqualTo(EstadoIndividualDeFirma.PENDIENTE);
        assertThat(f.evidencia()).isEmpty();
        assertThat(f.motivoRechazo()).isEmpty();
        assertThat(f.firmado()).isFalse();
    }

    @Test
    @DisplayName("registrar la firma lo marca como firmado con su evidencia")
    void registrarFirma() {
        Firmante f = Firmante.nuevo(CuentaAccesoId.de(1), 1, AHORA);
        EvidenciaDeFirma evidencia = new EvidenciaDeFirma("Ana Gómez", AHORA, null, null);

        f.registrarFirma(evidencia);

        assertThat(f.firmado()).isTrue();
        assertThat(f.evidencia()).contains(evidencia);
    }

    @Test
    @DisplayName("no se puede registrar la firma dos veces (INV-FIR-11)")
    void noSePuedeRefirmar() {
        Firmante f = Firmante.nuevo(CuentaAccesoId.de(1), 1, AHORA);
        f.registrarFirma(new EvidenciaDeFirma("Ana Gómez", AHORA, null, null));

        assertThatThrownBy(() -> f.registrarFirma(new EvidenciaDeFirma("Otra identidad", AHORA, null, null)))
                .isInstanceOf(ReglaDeNegocioViolada.class)
                .hasMessageContaining("ya está en estado");
    }

    @Test
    @DisplayName("no se puede rechazar un firmante que ya firmó")
    void noSePuedeRechazarUnoYaFirmado() {
        Firmante f = Firmante.nuevo(CuentaAccesoId.de(1), 1, AHORA);
        f.registrarFirma(new EvidenciaDeFirma("Ana Gómez", AHORA, null, null));

        assertThatThrownBy(() -> f.registrarRechazo("ya no quiero"))
                .isInstanceOf(ReglaDeNegocioViolada.class);
    }

    @Test
    @DisplayName("el rechazo exige un motivo")
    void elRechazoExigeMotivo() {
        Firmante f = Firmante.nuevo(CuentaAccesoId.de(1), 1, AHORA);

        assertThatThrownBy(() -> f.registrarRechazo("  "))
                .isInstanceOf(ReglaDeNegocioViolada.class);
    }

    @Test
    @DisplayName("cancelar por retiro no toca a un firmante ya resuelto")
    void cancelarPorRetiroEsIdempotente() {
        Firmante f = Firmante.nuevo(CuentaAccesoId.de(1), 1, AHORA);
        f.registrarFirma(new EvidenciaDeFirma("Ana Gómez", AHORA, null, null));

        f.cancelarPorRetiro();

        assertThat(f.firmado()).isTrue();
    }
}
