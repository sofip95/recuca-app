package co.recuca.arranque.adaptador;

import co.recuca.contratos.dominio.TipoContrato;
import co.recuca.novedades.dominio.TipoDeNovedad;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("DEC-212 · nombre del archivo para OpenSign y textos de los avisos")
class TextosVisiblesTest {

    @ParameterizedTest
    @CsvSource({
            "Entrega de dotación (2).pdf, Entrega_de_dotacion_2.pdf",
            "Año_Muñoz.PDF, Ano_Munoz.pdf",
            "Contrato_12_v1.pdf, Contrato_12_v1.pdf",
            "acta 17.12.2026.pdf, acta_17_12_2026.pdf",
            "¿¡!.pdf, documento.pdf",
            "../../etc/clave.pdf, etc_clave.pdf"
    })
    @DisplayName("el nombre que recibe OpenSign nunca lleva tildes, ñ, espacios ni paréntesis")
    void nombreParaElProveedor(String original, String esperado) {
        assertThat(ProveedorDeFirmaDigitalOpenSign.nombreParaElProveedor(original)).isEqualTo(esperado);
    }

    @Test
    @DisplayName("un nombre nulo o muy largo también sirve")
    void nombresExtremos() {
        assertThat(ProveedorDeFirmaDigitalOpenSign.nombreParaElProveedor(null)).isEqualTo("documento.pdf");
        assertThat(ProveedorDeFirmaDigitalOpenSign.nombreParaElProveedor("ñ".repeat(300) + ".pdf")).hasSize(104);
    }

    @Test
    @DisplayName("fechas, plazos y tipos se leen como los diría una persona")
    void textos() {
        assertThat(TextosParaAvisos.fecha(LocalDate.of(2026, 12, 31))).isEqualTo("31/12/2026");
        assertThat(TextosParaAvisos.plazo(1, "MESES")).isEqualTo("1 mes");
        assertThat(TextosParaAvisos.plazo(2, "MESES")).isEqualTo("2 meses");
        assertThat(TextosParaAvisos.plazo(15, "DIAS_CALENDARIO")).isEqualTo("15 días");
        for (TipoContrato tipo : TipoContrato.values()) {
            assertThat(TextosParaAvisos.tipo(tipo)).doesNotContain("_").isLowerCase();
        }
        for (TipoDeNovedad tipo : TipoDeNovedad.values()) {
            assertThat(TextosParaAvisos.tipo(tipo)).doesNotContain("_").isLowerCase();
        }
    }
}
