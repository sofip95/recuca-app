package co.recuca.arranque.adaptador;

import co.recuca.compartido.dominio.ReglaDeNegocioViolada;
import co.recuca.contratos.aplicacion.puerto.MotorDePlantillas;
import org.apache.poi.xwpf.usermodel.IBody;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.apache.poi.xwpf.usermodel.XWPFParagraph;
import org.apache.poi.xwpf.usermodel.XWPFRun;
import org.apache.poi.xwpf.usermodel.XWPFTable;
import org.apache.poi.xwpf.usermodel.XWPFTableCell;
import org.apache.poi.xwpf.usermodel.XWPFTableRow;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.CTText;
import org.springframework.stereotype.Component;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Adaptador de {@link MotorDePlantillas} con Apache POI (DEC-202).
 *
 * <h2>El problema de las marcas partidas</h2>
 *
 * <p>Word guarda el texto en «runs» y parte una misma palabra en varios por
 * motivos invisibles para quien escribe: corrección ortográfica, una tecla de
 * deshacer, un cambio de formato a mitad. {@code {{nombres}}} puede quedar
 * como {@code "{{nom"} + {@code "bres}}"}. Buscar la marca run por run no la
 * encontraría. Por eso se trabaja por párrafo: se unen los textos
 * ({@code <w:t>}) de todos sus runs, se buscan las marcas en el texto unido,
 * y cada reemplazo se escribe en el primer fragmento donde empezaba la marca,
 * vaciando lo que ocupaba en los siguientes. Así se conserva el formato del
 * inicio de la marca y no se tocan tabulaciones ni saltos, que no son
 * {@code <w:t>}.</p>
 *
 * <p>Recorre cuerpo, tablas (también anidadas), encabezados y pies de página.</p>
 */
@Component
public class MotorDePlantillasWord implements MotorDePlantillas {

    static final Pattern MARCA = Pattern.compile("\\{\\{\\s*([A-Za-z0-9_]+)\\s*\\}\\}");

    @Override
    public Set<String> marcasDe(byte[] docx) {
        Set<String> marcas = new LinkedHashSet<>();
        try (XWPFDocument doc = abrir(docx)) {
            recorrer(doc, p -> {
                Matcher m = MARCA.matcher(textoDe(fragmentos(p)));
                while (m.find()) marcas.add(m.group(1));
            });
        } catch (IOException e) {
            throw ilegible(e);
        }
        return marcas;
    }

    @Override
    public byte[] rellenar(byte[] docx, Map<String, String> valores) {
        try (XWPFDocument doc = abrir(docx); ByteArrayOutputStream salida = new ByteArrayOutputStream()) {
            recorrer(doc, p -> reemplazarEn(p, valores));
            doc.write(salida);
            return salida.toByteArray();
        } catch (IOException e) {
            throw ilegible(e);
        }
    }

    private static XWPFDocument abrir(byte[] docx) {
        try {
            return new XWPFDocument(new ByteArrayInputStream(docx));
        } catch (IOException | RuntimeException e) {
            throw ilegible(e);
        }
    }

    private static ReglaDeNegocioViolada ilegible(Exception e) {
        return new ReglaDeNegocioViolada("PLANTILLA_ILEGIBLE",
                "No se pudo leer el archivo como un documento de Word (.docx): " + e.getMessage());
    }

    private static void recorrer(XWPFDocument doc, Consumer<XWPFParagraph> accion) {
        recorrerCuerpo(doc, accion);
        doc.getHeaderList().forEach(h -> recorrerCuerpo(h, accion));
        doc.getFooterList().forEach(f -> recorrerCuerpo(f, accion));
    }

    private static void recorrerCuerpo(IBody cuerpo, Consumer<XWPFParagraph> accion) {
        cuerpo.getParagraphs().forEach(accion);
        for (XWPFTable tabla : cuerpo.getTables()) recorrerTabla(tabla, accion);
    }

    private static void recorrerTabla(XWPFTable tabla, Consumer<XWPFParagraph> accion) {
        for (XWPFTableRow fila : tabla.getRows()) {
            for (XWPFTableCell celda : fila.getTableCells()) recorrerCuerpo(celda, accion);
        }
    }

    /** Los {@code <w:t>} del párrafo, en orden. */
    private static List<CTText> fragmentos(XWPFParagraph p) {
        List<CTText> textos = new ArrayList<>();
        for (XWPFRun run : p.getRuns()) {
            textos.addAll(run.getCTR().getTList());
        }
        return textos;
    }

    private static String textoDe(List<CTText> textos) {
        StringBuilder sb = new StringBuilder();
        for (CTText t : textos) sb.append(t.getStringValue());
        return sb.toString();
    }

    private static void reemplazarEn(XWPFParagraph p, Map<String, String> valores) {
        List<CTText> textos = fragmentos(p);
        String unido = textoDe(textos);
        Matcher m = MARCA.matcher(unido);
        List<int[]> coincidencias = new ArrayList<>();
        List<String> reemplazos = new ArrayList<>();
        while (m.find()) {
            String valor = valores.get(m.group(1));
            if (valor == null) continue; // sin valor: se deja la marca (la aplicación ya lo impidió, FE-02)
            coincidencias.add(new int[]{m.start(), m.end()});
            reemplazos.add(valor);
        }
        // De atrás hacia adelante, para que las posiciones de las anteriores sigan valiendo.
        for (int k = coincidencias.size() - 1; k >= 0; k--) {
            reemplazar(textos, coincidencias.get(k)[0], coincidencias.get(k)[1], reemplazos.get(k));
        }
    }

    /** Sustituye [inicio, fin) del texto unido, repartido entre los fragmentos. */
    private static void reemplazar(List<CTText> textos, int inicio, int fin, String valor) {
        int pos = 0;
        boolean escrito = false;
        for (CTText t : textos) {
            String s = t.getStringValue();
            int desde = pos;
            int hasta = pos + s.length();
            pos = hasta;
            if (hasta <= inicio || desde >= fin) continue;
            int a = Math.max(inicio, desde) - desde;
            int b = Math.min(fin, hasta) - desde;
            String nuevo = s.substring(0, a) + (escrito ? "" : valor) + s.substring(b);
            escrito = true;
            t.setStringValue(nuevo);
            // Sin xml:space="preserve", Word se come los espacios de los bordes.
            t.setSpace(org.apache.xmlbeans.impl.xb.xmlschema.SpaceAttribute.Space.PRESERVE);
        }
    }
}
