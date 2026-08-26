package co.recuca.seguridad.dominio;

import co.recuca.seguridad.dominio.error.ContrasenaNoCumplePolitica;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.assertThatCode;

@DisplayName("RF-USR-08 · Política de contraseñas")
class PoliticaContrasenaTest {

    private final PoliticaContrasena politica = new PoliticaContrasena();

    private static ContrasenaEnClaro c(String texto) {
        return ContrasenaEnClaro.deTextoDelBorde(texto);
    }

    @Test
    @DisplayName("acepta una contraseña que cumple las cuatro reglas")
    void aceptaContrasenaValida() {
        assertThatCode(() -> politica.exigirCumplimiento(
                c("orquidea-de-monteverde"), false, false, "1094512345"))
                .doesNotThrowAnyException();
    }

    @Test
    @DisplayName("rechaza menos de doce caracteres")
    void rechazaCorta() {
        assertThatThrownBy(() -> politica.exigirCumplimiento(c("corta12345"), false, false, null))
                .isInstanceOf(ContrasenaNoCumplePolitica.class)
                .hasMessageContaining("al menos 12 caracteres");
    }

    @Test
    @DisplayName("rechaza exactamente once y acepta exactamente doce")
    void limiteExacto() {
        assertThatThrownBy(() -> politica.exigirCumplimiento(c("a".repeat(11)), false, false, null))
                .isInstanceOf(ContrasenaNoCumplePolitica.class);
        assertThatCode(() -> politica.exigirCumplimiento(c("a".repeat(12)), false, false, null))
                .doesNotThrowAnyException();
    }

    @Test
    @DisplayName("rechaza una contraseña que figura en listas de filtraciones")
    void rechazaComprometida() {
        assertThatThrownBy(() -> politica.exigirCumplimiento(c("contrasena123"), true, false, null))
                .isInstanceOf(ContrasenaNoCumplePolitica.class)
                .hasMessageContaining("filtradas");
    }

    @Test
    @DisplayName("rechaza reutilizar una de las cinco anteriores")
    void rechazaReutilizada() {
        assertThatThrownBy(() -> politica.exigirCumplimiento(c("orquidea-de-monteverde"), false, true, null))
                .isInstanceOf(ContrasenaNoCumplePolitica.class)
                .hasMessageContaining("últimas 5");
    }

    @Test
    @DisplayName("rechaza el número de documento del titular")
    void rechazaDocumentoDelTitular() {
        assertThatThrownBy(() -> politica.exigirCumplimiento(
                c("109451234567"), false, false, "109451234567"))
                .isInstanceOf(ContrasenaNoCumplePolitica.class)
                .hasMessageContaining("número de documento");
    }

    @Test
    @DisplayName("acumula todos los incumplimientos en vez de abortar en el primero")
    void acumulaIncumplimientos() {
        assertThatThrownBy(() -> politica.exigirCumplimiento(c("123456"), true, true, "123456"))
                .isInstanceOf(ContrasenaNoCumplePolitica.class)
                .satisfies(e -> assertThat(((ContrasenaNoCumplePolitica) e).incumplimientos())
                        .hasSize(4));
    }

    @Test
    @DisplayName("la cuenta de respaldo no tiene titular y esa regla no aplica")
    void sinTitularNoAplicaLaReglaDelDocumento() {
        assertThatCode(() -> politica.exigirCumplimiento(
                c("clave-de-la-gerencia"), false, false, null))
                .doesNotThrowAnyException();
    }
}
