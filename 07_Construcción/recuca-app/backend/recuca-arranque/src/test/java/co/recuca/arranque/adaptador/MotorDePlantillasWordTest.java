package co.recuca.arranque.adaptador;

import co.recuca.compartido.dominio.ReglaDeNegocioViolada;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.apache.poi.xwpf.usermodel.XWPFHeader;
import org.apache.poi.xwpf.usermodel.XWPFParagraph;
import org.apache.poi.xwpf.usermodel.XWPFRun;
import org.apache.poi.xwpf.usermodel.XWPFTable;
import org.apache.poi.wp.usermodel.HeaderFooterType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DisplayName("CU-034/CU-036 · motor de plantillas de Word (DEC-202)")
class MotorDePlantillasWordTest {

    private final MotorDePlantillasWord motor = new MotorDePlantillasWord();

    @Test
    @DisplayName("encuentra las marcas en cuerpo, tablas y encabezado, aunque Word las parta en varios runs")
    void encuentraMarcas() throws Exception {
        assertThat(motor.marcasDe(plantilla()))
                .containsExactlyInAnyOrder("nombres", "apellidos", "identidad_numero", "cargo", "fecha_inicio");
    }

    @Test
    @DisplayName("rellena todas las marcas, conserva el formato del run y el texto de alrededor")
    void rellena() throws Exception {
        byte[] lleno = motor.rellenar(plantilla(), Map.of(
                "nombres", "Ana María", "apellidos", "Pérez Gómez", "identidad_numero", "1234567890",
                "cargo", "Guía turística", "fecha_inicio", "15 de enero de 2026"));

        try (XWPFDocument doc = new XWPFDocument(new ByteArrayInputStream(lleno))) {
            String cuerpo = doc.getParagraphs().stream().map(XWPFParagraph::getText).collect(Collectors.joining("\n"));
            assertThat(cuerpo).contains("Entre RECUCA y Ana María Pérez Gómez, con cédula 1234567890.");
            assertThat(cuerpo).doesNotContain("{{");
            assertThat(doc.getTables().get(0).getRow(0).getCell(1).getText()).isEqualTo("Guía turística");
            assertThat(doc.getHeaderList().get(0).getText()).contains("Inicio: 15 de enero de 2026");

            // La marca partida empezaba en un run en negrilla: el valor queda en negrilla.
            XWPFRun primero = doc.getParagraphs().get(0).getRuns().stream()
                    .filter(r -> r.text().contains("Ana María")).findFirst().orElseThrow();
            assertThat(primero.isBold()).isTrue();
        }
    }

    @Test
    @DisplayName("un archivo que no es Word se rechaza con PLANTILLA_ILEGIBLE")
    void archivoIlegible() {
        assertThatThrownBy(() -> motor.marcasDe("no soy un docx".getBytes(StandardCharsets.UTF_8)))
                .isInstanceOf(ReglaDeNegocioViolada.class)
                .hasMessageContaining("documento de Word");
    }

    /** Un Word con marcas partidas a propósito, una tabla y un encabezado. */
    static byte[] plantilla() throws Exception {
        try (XWPFDocument doc = new XWPFDocument(); ByteArrayOutputStream salida = new ByteArrayOutputStream()) {
            XWPFParagraph p = doc.createParagraph();
            p.createRun().setText("Entre RECUCA y ");
            XWPFRun negrilla = p.createRun();
            negrilla.setBold(true);
            negrilla.setText("{{nom");          // la marca empieza aquí, en negrilla...
            p.createRun().setText("bres}} {{");  // ...y termina en otro run
            p.createRun().setText("apellidos}}, con cédula {{identidad_numero}}.");

            XWPFTable tabla = doc.createTable(1, 2);
            tabla.getRow(0).getCell(0).setText("Cargo");
            tabla.getRow(0).getCell(1).setText("{{ cargo }}");

            XWPFHeader encabezado = doc.createHeader(HeaderFooterType.DEFAULT);
            encabezado.createParagraph().createRun().setText("Inicio: {{fecha_inicio}}");

            doc.write(salida);
            return salida.toByteArray();
        }
    }
}
