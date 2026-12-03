package co.recuca.arranque.web;

import org.apache.poi.ss.usermodel.BorderStyle;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.FillPatternType;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.HorizontalAlignment;
import org.apache.poi.ss.usermodel.IndexedColors;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.VerticalAlignment;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFCellStyle;
import org.apache.poi.xssf.usermodel.XSSFClientAnchor;
import org.apache.poi.xssf.usermodel.XSSFColor;
import org.apache.poi.xssf.usermodel.XSSFDrawing;
import org.apache.poi.xssf.usermodel.XSSFSheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.math.BigDecimal;

/**
 * Plomería genérica de POI (estilos, celdas, imágenes) que no depende de ninguna constante de
 * negocio: compartida por los distintos libros de Excel (ver {@link LibroDeCaracterizacionDeAusentismo},
 * {@link LibroDePerfilSociodemografico}) para no repetir el mismo código de bajo nivel en cada uno
 * (hallazgo de revisión).
 */
final class UtilidadesExcel {

    private UtilidadesExcel() {}

    static CellStyle estiloDeEncabezado(Workbook libro) {
        CellStyle estilo = libro.createCellStyle();
        Font negrita = libro.createFont();
        negrita.setFontName("Arial");
        negrita.setBold(true);
        estilo.setFont(negrita);
        estilo.setFillForegroundColor(IndexedColors.GREY_25_PERCENT.getIndex());
        estilo.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        estilo.setAlignment(HorizontalAlignment.LEFT);
        estilo.setBorderBottom(BorderStyle.THIN);
        return estilo;
    }

    /** Mismo relleno sólido Arial 10 que usa el archivo original para encabezados y filas de total/indicador. */
    static CellStyle estiloConColor(XSSFWorkbook libro, int r, int g, int b, boolean negrita) {
        XSSFCellStyle estilo = libro.createCellStyle();
        Font fuente = libro.createFont();
        fuente.setFontName("Arial");
        fuente.setFontHeightInPoints((short) 10);
        fuente.setBold(negrita);
        estilo.setFont(fuente);
        estilo.setFillForegroundColor(new XSSFColor(new byte[] {(byte) r, (byte) g, (byte) b}, null));
        estilo.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        estilo.setAlignment(HorizontalAlignment.LEFT);
        estilo.setVerticalAlignment(VerticalAlignment.CENTER);
        estilo.setWrapText(true);
        estilo.setBorderBottom(BorderStyle.THIN);
        estilo.setBorderTop(BorderStyle.THIN);
        estilo.setBorderLeft(BorderStyle.THIN);
        estilo.setBorderRight(BorderStyle.THIN);
        return estilo;
    }

    /**
     * Inserta una imagen empotrada en el classpath (logo, figuras de referencia), anclada en
     * píxeles desde (col,fila). No usa {@code Picture.resize()}: depende de los anchos de columna
     * y altos de fila vigentes en el momento exacto en que se llama, así que el mismo logo salía
     * de un tamaño en una hoja y de otro distinto en otra, según qué tanto se hubieran ajustado ya
     * las columnas (hallazgo de prueba). Aquí se calcula a mano, acumulando los anchos/altos reales
     * de la hoja hasta cubrir el tamaño real de la imagen en píxeles — determinista sin importar
     * en qué momento del armado de la hoja se inserte.
     *
     * Nota sobre precisión: un ancla de una sola celda con dx2/dy2 mayor que el ancho/alto propio de
     * esa celda NO funciona — Excel recorta la imagen al tamaño de la celda al abrir el archivo
     * (comprobado por COM), así que hace falta abarcar celdas reales. Eso deja un límite de
     * precisión que no depende de este código: la conversión de caracteres a píxeles que usa POI
     * para decidir cuántas columnas abarcar no es idéntica a la que hace Excel al renderizar esas
     * mismas columnas (difieren ~2-3%, más notorio cuantas más columnas haya que atravesar — por
     * eso el logo de Información, que cabe entero en una sola columna muy ancha, sale exacto, y el
     * de Base de Datos, que abarca varias columnas angostas, queda con un ~2% de más de ancho). No
     * es un error de este código sino un límite de la API; no vale la pena perseguirlo más allá de
     * esto sin fijar la versión de Excel/fuente del usuario como entrada del cálculo.
     */
    static void insertarImagen(XSSFSheet hoja, String recursoClasspath, int col, int fila, int anchoPx, int altoPx) {
        byte[] datos = cargarImagen(recursoClasspath);
        if (datos == null) return;
        XSSFWorkbook libro = hoja.getWorkbook();
        int indice = libro.addPicture(datos, Workbook.PICTURE_TYPE_PNG);
        XSSFDrawing dibujo = hoja.getDrawingPatriarch() != null ? hoja.getDrawingPatriarch()
                : hoja.createDrawingPatriarch();

        int colFinal = col;
        double restanteAncho = anchoPx;
        while (restanteAncho > anchoDeColumnaVisibleEnPx(hoja, colFinal)) {
            restanteAncho -= anchoDeColumnaVisibleEnPx(hoja, colFinal);
            colFinal++;
        }
        int dx2 = (int) Math.round(restanteAncho * org.apache.poi.util.Units.EMU_PER_PIXEL);

        int filaFinal = fila;
        double restanteAlto = altoPx;
        while (restanteAlto > altoDeFilaEnPx(hoja, filaFinal)) {
            restanteAlto -= altoDeFilaEnPx(hoja, filaFinal);
            filaFinal++;
        }
        int dy2 = (int) Math.round(restanteAlto * org.apache.poi.util.Units.EMU_PER_PIXEL);

        XSSFClientAnchor ancla = dibujo.createAnchor(0, 0, dx2, dy2, col, fila, colFinal, filaFinal);
        dibujo.createPicture(ancla, indice);
    }

    /**
     * 0 para una columna oculta: {@code getColumnWidthInPixels} devuelve el ancho GUARDADO aunque
     * esté oculta (ocultar solo pone una bandera, no borra el ancho) — sumarlo como si se viera
     * dejaba la imagen más angosta de lo real (hallazgo de prueba: la columna oculta "se comía"
     * parte del ancho que debía ir a las columnas visibles siguientes).
     */
    private static double anchoDeColumnaVisibleEnPx(XSSFSheet hoja, int numeroColumna) {
        return hoja.isColumnHidden(numeroColumna) ? 0 : hoja.getColumnWidthInPixels(numeroColumna);
    }

    private static double altoDeFilaEnPx(XSSFSheet hoja, int numeroFila) {
        Row fila = hoja.getRow(numeroFila);
        float puntos = fila != null ? fila.getHeightInPoints() : hoja.getDefaultRowHeightInPoints();
        return puntos * 96f / 72f;
    }

    private static byte[] cargarImagen(String recursoClasspath) {
        try (InputStream in = UtilidadesExcel.class.getClassLoader().getResourceAsStream(recursoClasspath)) {
            if (in == null) return null;
            return in.readAllBytes();
        } catch (IOException e) {
            throw new UncheckedIOException("No se pudo cargar la imagen " + recursoClasspath, e);
        }
    }

    static void texto(Row fila, int columna, String valor) {
        if (valor != null) {
            fila.createCell(columna).setCellValue(valor);
        }
    }

    static void numero(Row fila, int columna, Integer valor) {
        if (valor != null) {
            fila.createCell(columna).setCellValue(valor);
        }
    }

    static void numero(Row fila, int columna, BigDecimal valor) {
        if (valor != null) {
            fila.createCell(columna).setCellValue(valor.doubleValue());
        }
    }

    /** Igual que {@link #numero(Row, int, BigDecimal)} pero con un estilo de celda (p. ej. moneda). */
    static void numero(Row fila, int columna, BigDecimal valor, CellStyle estilo) {
        if (valor != null) {
            Cell c = fila.createCell(columna);
            c.setCellValue(valor.doubleValue());
            c.setCellStyle(estilo);
        }
    }

    static void formula(Row fila, int columna, String formula) {
        fila.createCell(columna).setCellFormula(formula);
    }

    /** Igual que {@link #formula(Row, int, String)} pero con un estilo de celda (p. ej. moneda). */
    static void formula(Row fila, int columna, String formula, CellStyle estilo) {
        Cell c = fila.createCell(columna);
        c.setCellFormula(formula);
        c.setCellStyle(estilo);
    }
}
