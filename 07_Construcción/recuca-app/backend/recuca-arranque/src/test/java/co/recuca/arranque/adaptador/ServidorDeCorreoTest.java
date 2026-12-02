package co.recuca.arranque.adaptador;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

@DisplayName("DEC-209 · diseño común de los correos")
class ServidorDeCorreoTest {

    @Test
    @DisplayName("una línea en blanco separa párrafos; un salto simple es un <br>; el texto se escapa")
    void parrafos() {
        assertThat(ServidorDeCorreo.parrafos("Hola.\n\nUsuario: a@b.co\nClave: <su cédula>"))
                .isEqualTo("<p style=\"margin:0 0 12px\">Hola.</p>"
                        + "<p style=\"margin:0 0 12px\">Usuario: a@b.co<br>Clave: &lt;su cédula&gt;</p>");
    }

    @Test
    @DisplayName("todo correo lleva el encabezado de Recuca y el pie de correo automático, en HTML y en texto")
    void encabezadoYPie() {
        String html = ServidorDeCorreo.conDiseno("<p>Contenido</p>");
        assertThat(html).contains(">Recuca</div>").contains("<p>Contenido</p>").contains("correo automático");
        assertThat(ServidorDeCorreo.conPieDeTexto("Hola.\n")).isEqualTo("Hola.\n\n--\n" + ServidorDeCorreo.PIE);
    }

    @Test
    @DisplayName("el botón escapa el enlace")
    void boton() {
        assertThat(ServidorDeCorreo.boton("https://x.co/a?b=1&c=2", "Abrir"))
                .contains("href=\"https://x.co/a?b=1&amp;c=2\"").contains(">Abrir</a>");
    }
}
