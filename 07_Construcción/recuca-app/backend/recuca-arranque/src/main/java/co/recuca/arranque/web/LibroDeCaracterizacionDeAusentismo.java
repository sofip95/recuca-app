package co.recuca.arranque.web;

import static co.recuca.arranque.web.UtilidadesExcel.estiloConColor;
import static co.recuca.arranque.web.UtilidadesExcel.estiloDeEncabezado;
import static co.recuca.arranque.web.UtilidadesExcel.formula;
import static co.recuca.arranque.web.UtilidadesExcel.insertarImagen;
import static co.recuca.arranque.web.UtilidadesExcel.numero;
import static co.recuca.arranque.web.UtilidadesExcel.texto;

import co.recuca.novedades.aplicacion.casodeuso.ExportarCaracterizacionDeAusentismo;
import co.recuca.novedades.aplicacion.puerto.NovedadRepositorio.FilaDeCaracterizacion;
import co.recuca.novedades.dominio.TipoDeNovedad;
import org.apache.poi.ss.usermodel.BorderStyle;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.HorizontalAlignment;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.VerticalAlignment;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.ClientAnchor;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.ss.util.CellReference;
import org.apache.poi.xddf.usermodel.chart.AxisCrosses;
import org.apache.poi.xddf.usermodel.chart.AxisPosition;
import org.apache.poi.xddf.usermodel.chart.BarDirection;
import org.apache.poi.xddf.usermodel.chart.ChartTypes;
import org.apache.poi.xddf.usermodel.chart.LegendPosition;
import org.apache.poi.xddf.usermodel.chart.XDDFBarChartData;
import org.apache.poi.xddf.usermodel.chart.XDDFCategoryAxis;
import org.apache.poi.xddf.usermodel.chart.XDDFChartData;
import org.apache.poi.xddf.usermodel.chart.XDDFChartLegend;
import org.apache.poi.xddf.usermodel.chart.XDDFDataSourcesFactory;
import org.apache.poi.xddf.usermodel.chart.XDDFLineChartData;
import org.apache.poi.xddf.usermodel.chart.XDDFNumericalDataSource;
import org.apache.poi.xddf.usermodel.chart.XDDFValueAxis;
import org.apache.poi.xssf.usermodel.XSSFChart;
import org.apache.poi.xssf.usermodel.XSSFClientAnchor;
import org.apache.poi.xssf.usermodel.XSSFDrawing;
import org.apache.poi.xssf.usermodel.XSSFPicture;
import org.apache.poi.xssf.usermodel.XSSFSheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Caracterización de ausentismo (RGH-008): reconstruye, hoja por hoja, el
 * formato original con el que Sofía trabaja a mano, con los datos reales del
 * sistema y las doce áreas/gráficas que el formato original trae.
 *
 * <h2>Lo que es «exactamente igual» y lo que no puede serlo</h2>
 *
 * <p>Mismas 19 hojas del original (más dos nuevas: el catálogo de códigos y
 * el detalle de todos los tipos de ausentismo, a pedido de Sofía), mismos
 * nombres de columna, mismas fórmulas de "Base de Datos" e "Indicadores por
 * Causa Médica" (se verificaron una por una contra el archivo real, abriendo
 * con Excel), mismos catorce gráficos, con los mismos datos que grafican.</p>
 *
 * <p>Lo que SÍ cambia por una razón técnica real: el archivo original es
 * {@code .xls} (formato binario de 2003), y sus catorce gráficos viven como
 * objetos de ese formato legado. Apache POI —lo único que puede correr en el
 * servidor, sin Excel instalado— no tiene forma confiable de leer o escribir
 * esos objetos; solo sabe crear gráficos nativos del formato moderno
 * {@code .xlsx} (que es lo que este archivo entrega). Son gráficos reales,
 * con los mismos datos y el mismo propósito, pero con el estilo visual que
 * Excel moderno les da por defecto, no un calco a pixel del gráfico de 2013.</p>
 *
 * <h2>Base de Datos: solo causa médica, igual que el original</h2>
 *
 * <p>"TIPO DE EVENTO" en el original admite únicamente A.T./E.L./A.C.-E.G.:
 * vacaciones, permisos, licencias, etc. no caben ahí por diseño (no son
 * "causa médica"). Esos quedan en la hoja nueva "Detalle de novedades".</p>
 *
 * <h2>Un hallazgo real en el archivo de Sofía</h2>
 *
 * <p>La columna "COSTOS ASEGURADOS A.C. - E.G." de "Base de Datos" no es una
 * fórmula en el archivo real: son números sueltos, distintos en cada fila
 * (85800, 57200…), que alguien pegó como valores en algún momento. Para las
 * filas que este export genera, se usa la fórmula que el propio formato
 * documenta en "Instrucciones Formato" (EPS cubre 66% desde el día 4), igual
 * patrón que ya usan "COSTOS ASEGURADOS A.T." y "COSTOS ASUMIDOS A.C. - E.G.",
 * que sí son fórmulas vivas en el archivo real.</p>
 */
final class LibroDeCaracterizacionDeAusentismo {

    private static final int K_INDICE = 20_000; // El archivo real usa esta constante, no la de 240.000 del instructivo.
    private static final int HORAS_POR_DIA = 8;

    private static final Map<TipoDeNovedad, String> ETIQUETAS = new LinkedHashMap<>();
    static {
        ETIQUETAS.put(TipoDeNovedad.VACACIONES, "Vacaciones");
        ETIQUETAS.put(TipoDeNovedad.PERMISO, "Permiso");
        ETIQUETAS.put(TipoDeNovedad.LICENCIA_DE_MATERNIDAD, "Licencia de maternidad");
        ETIQUETAS.put(TipoDeNovedad.LICENCIA_DE_PATERNIDAD, "Licencia de paternidad");
        ETIQUETAS.put(TipoDeNovedad.LICENCIA_DE_LUTO, "Licencia de luto");
        ETIQUETAS.put(TipoDeNovedad.LICENCIA_DE_CALAMIDAD_DOMESTICA, "Licencia de calamidad doméstica");
        ETIQUETAS.put(TipoDeNovedad.INCAPACIDAD_DE_ORIGEN_COMUN, "Incapacidad de origen común (A.C. - E.G.)");
        ETIQUETAS.put(TipoDeNovedad.AUSENCIA_INJUSTIFICADA, "Ausencia injustificada");
        ETIQUETAS.put(TipoDeNovedad.EVENTO_CAPACITACION, "Evento o capacitación");
        ETIQUETAS.put(TipoDeNovedad.ACCIDENTE_DE_TRABAJO, "Accidente de trabajo (A.T.)");
        ETIQUETAS.put(TipoDeNovedad.ENFERMEDAD_LABORAL, "Enfermedad laboral (E.L.)");
        ETIQUETAS.put(TipoDeNovedad.SANCION_DISCIPLINARIA, "Sanción disciplinaria");
    }

    private static final List<String> MESES = List.of(
            "ENERO", "FEBRERO", "MARZO", "ABRIL", "MAYO", "JUNIO", "JULIO", "AGOSTO",
            "SEPTIEMBRE", "OCTUBRE", "NOVIEMBRE", "DICIEMBRE");

    // ---- Columnas de "Base de Datos" (0-index) ----
    private static final int BD_MES = 0, BD_NOMBRE = 1, BD_CEDULA = 2, BD_CARGO = 3, BD_AREA = 4, BD_TIPO = 5,
            BD_PERIODO_INICIAL = 6, BD_PERIODO_FINAL = 7, BD_DIAS_INCAPACIDAD = 8, BD_PRORROGA = 9,
            BD_TOTAL_DIAS = 10, BD_DIAS_CARGADOS = 11, BD_DIAS_O_CARGADOS = 12, BD_CODIGO_DIAGNOSTICO = 13,
            BD_DESCRIPCION_CATEGORIA = 14, BD_OBSERVACIONES = 15, BD_SALARIO_BASE = 16, BD_SALARIO_DIA = 17,
            BD_DIAS_ASEG_AT = 18, BD_DIAS_ASEG_ACEG_1 = 19, BD_DIAS_ASEG_ACEG_2 = 20, BD_DIAS_ASEG_ACEG_3 = 21,
            BD_COSTOS_ASEG_AT = 22, BD_COSTOS_ASEG_ACEG = 23, BD_DIAS_ASUM_AT = 24, BD_DIAS_ASUM_ACEG = 25,
            BD_COSTOS_ASUM_AT = 26, BD_COSTOS_ASUM_ACEG = 27;
    private static final int BD_PRIMERA_FILA_DATOS = 7; // fila 8 de Excel (0-index 7)
    private static final int BD_ULTIMA_FILA_RANGO = 2004; // mismo rango abierto que el original ($8:$2005)

    // Pequeña tabla de resumen (AE:AG, filas 18-20 de Excel) que alimenta las dos gráficas de causa
    // médica ancladas a la derecha de la tabla principal — ver {@link #hojaDeBaseDeDatos}.
    private static final int BD_PEQ_TABLA_COL_ORIGEN = 30, BD_PEQ_TABLA_COL_CANTIDAD = 31, BD_PEQ_TABLA_COL_DIAS = 32;
    private static final int BD_PEQ_TABLA_FILA_ENCABEZADO = 17, BD_PEQ_TABLA_FILA_AT = 18, BD_PEQ_TABLA_FILA_ACEG = 19;

    // ---- Filas de "Indicadores por Causa Médica" (0-index) ----
    private static final int IND_HEADER = 4, IND_NTT = 5, IND_HHT = 6, IND_AREA_BASE = 7, IND_BLOQUE_TAMANO = 9,
            IND_NUM_BLOQUES = 11;
    private static final int IND_TOTAL_AT_CUENTA = 107, IND_TOTAL_AT_DIAS = 108, IND_TOTAL_AT_DIAS_O_CARGADOS = 109,
            IND_TOTAL_EL_CUENTA = 110, IND_TOTAL_EL_DIAS = 111, IND_TOTAL_EL_DIAS_O_CARGADOS = 112,
            IND_TOTAL_ACEG_CUENTA = 113, IND_TOTAL_ACEG_DIAS = 114;
    private static final int IND_TOTAL_EVENTOS = 115, IND_TOTAL_DIAS_SALUD = 116, IND_TOTAL_DIAS_O_CARG_AT_EL = 117;
    private static final int IND_TA = 118, IND_IF_AT = 119, IND_IS_AT = 120, IND_ILI_AT = 121, IND_PIG_EL = 122,
            IND_PPG_EL = 123, IND_PIG_ACEG = 124, IND_PPG_ACEG = 125, IND_PIG_EVENTOS = 126;
    private static final int IND_COL_VARIABLE = 0, IND_COL_CODIGO = 1, IND_COL_ENERO = 2, IND_COL_TOTAL = 14;

    private LibroDeCaracterizacionDeAusentismo() {}

    static byte[] armar(ExportarCaracterizacionDeAusentismo.Resultado resultado, LocalDate hoy) {
        try (XSSFWorkbook libro = new XSSFWorkbook();
             ByteArrayOutputStream salida = new ByteArrayOutputStream()) {

            CellStyle estiloFecha = libro.createCellStyle();
            estiloFecha.setDataFormat(libro.getCreationHelper().createDataFormat().getFormat("dd/mm/yyyy"));

            Map<String, Long> ordenDeAreas = ordenarAreasPorFrecuencia(resultado.filas());
            List<String> areasAsignadas = new ArrayList<>(ordenDeAreas.keySet());

            hojaDeInformacion(libro, resultado, hoy, areasAsignadas);
            hojaDeInstrucciones(libro);
            hojaDeCatalogoDeTipos(libro);
            hojaDeDetalle(libro, resultado.filas());
            hojaDeBaseDeDatos(libro, resultado.filas(), estiloFecha, areasAsignadas);
            XSSFSheet hojaIndicadores = hojaDeIndicadores(libro, resultado, areasAsignadas);
            hojaDeDistribucionPorAreas(libro, hojaIndicadores, areasAsignadas);
            hojaDeIndiceSimple(libro, hojaIndicadores, "T.A.", "TASA DE ACCIDENTALIDAD (T.A.)", IND_TA, false);
            hojaDeIndiceSimple(libro, hojaIndicadores, "I.F. A.T.", "ÍNDICE DE FRECUENCIA DE ACCIDENTE DE TRABAJO (I.F. A.T.)", IND_IF_AT, false);
            hojaDeIndiceSimple(libro, hojaIndicadores, "I.S. A.T.", "ÍNDICE DE SEVERIDAD DE ACCIDENTE DE TRABAJO (I.S. A.T.)", IND_IS_AT, false);
            hojaDeIndiceSimple(libro, hojaIndicadores, "I.L.I. A.T.", "ÍNDICE DE LESIONES INCAPACITANTES (I.L.I. A.T.)", IND_ILI_AT, false);
            hojaDeIndiceSimple(libro, hojaIndicadores, "P.I.G. E.L.", "PROPORCIÓN DE INCIDENCIA GENERAL DE E.L. (P.I.G.)", IND_PIG_EL, true);
            hojaDeIndiceSimple(libro, hojaIndicadores, "P.P.G. E.L.", "PROPORCIÓN DE PREVALENCIA GENERAL DE E.L. (P.P.G.)", IND_PPG_EL, true);
            hojaDeIndiceSimple(libro, hojaIndicadores, "P.I.G. A.C. E.G.", "PROPORCIÓN DE INCIDENCIA A.C. - E.G. (P.I.G.)", IND_PIG_ACEG, true);
            hojaDeIndiceSimple(libro, hojaIndicadores, "P.P.G. A.C. E.G.", "PROPORCIÓN DE PREVALENCIA A.C. - E.G. (P.P.G.)", IND_PPG_ACEG, true);
            hojaDeTresSeries(libro, hojaIndicadores, "Eventos A.T.- E.L.- A.C.- E.G", "N° DE EVENTOS POR CAUSA MÉDICA",
                    IND_TOTAL_AT_CUENTA, IND_TOTAL_EL_CUENTA, IND_TOTAL_ACEG_CUENTA);
            hojaDeTresSeries(libro, hojaIndicadores, "Días A.T.-E.P.-A.C.-E.G.", "N° DE DÍAS DE INCAPACIDAD POR CAUSA MÉDICA",
                    IND_TOTAL_AT_DIAS, IND_TOTAL_EL_DIAS, IND_TOTAL_ACEG_DIAS);
            hojaDeRelacion(libro, hojaIndicadores, "Relación A.T. - Días Perdidos", "A.T.", IND_TOTAL_AT_CUENTA, IND_TOTAL_AT_DIAS);
            hojaDeRelacion(libro, hojaIndicadores, "Relación E.L. - Días Perdidos", "E.L.", IND_TOTAL_EL_CUENTA, IND_TOTAL_EL_DIAS);
            hojaDeRelacion(libro, hojaIndicadores, "Relación A.C. y E.G. - Días Per", "A.C. - E.G.", IND_TOTAL_ACEG_CUENTA, IND_TOTAL_ACEG_DIAS);

            // El 360 completo (las doce novedades, no solo causa médica), a pedido directo de Sofía:
            // "Indicadores por Causa Medica" y sus 14 gráficas de arriba se quedan intactas con su
            // metodología legal (Resolución 0312/2019), que solo tiene sentido para A.T./E.L./A.C.-E.G.
            // Esta sección aparte es la vista general del resto de tipos (vacaciones, permisos,
            // licencias, sanción disciplinaria, etc.), ya incluidos también en "Base de Datos".
            XSSFSheet hojaResumenGeneral = hojaDeResumenGeneral(libro);
            hojaDeTendenciaMensualPorTipo(libro, hojaResumenGeneral, "Eventos por Tipo de Novedad",
                    "N° DE EVENTOS POR TIPO DE NOVEDAD Y MES (TODAS)", RG_FILA_EVENTOS_BASE, true);
            hojaDeTendenciaMensualPorTipo(libro, hojaResumenGeneral, "Días por Tipo de Novedad",
                    "N° DE DÍAS TOTALES POR TIPO DE NOVEDAD Y MES (TODAS)", RG_FILA_DIAS_BASE, false);

            hojaDeCodigoDeDiagnostico(libro);

            libro.write(salida);
            return salida.toByteArray();
        } catch (IOException e) {
            throw new UncheckedIOException("No se pudo generar el archivo de caracterización de ausentismo.", e);
        }
    }

    /** Las áreas con más eventos de causa médica van primero: a esas les toca letra propia (A..J); el resto, "OTRAS ÁREAS". */
    private static Map<String, Long> ordenarAreasPorFrecuencia(List<FilaDeCaracterizacion> filas) {
        Map<String, Long> conteo = new LinkedHashMap<>();
        for (FilaDeCaracterizacion f : filas) {
            if (!TipoDeNovedad.CAUSA_MEDICA.contains(f.tipo())) continue;
            String area = f.area() == null || f.area().isBlank() ? "SIN ÁREA" : f.area();
            conteo.merge(area, 1L, Long::sum);
        }
        Map<String, Long> ordenado = new TreeMap<>(Comparator.comparing((String a) -> -conteo.get(a)).thenComparing(a -> a));
        ordenado.putAll(conteo);
        return ordenado;
    }

    /** "A".."J" para las primeras diez; de ahí en adelante, todas caen en el cajón "OTRAS ÁREAS" (mismo límite del formato original). */
    private static String etiquetaDeBloque(List<String> areasAsignadas, int indiceBloque) {
        if (indiceBloque < 10) {
            if (indiceBloque < areasAsignadas.size()) return areasAsignadas.get(indiceBloque);
            return String.valueOf((char) ('A' + indiceBloque)) + " (sin asignar)";
        }
        return "OTRAS ÁREAS";
    }

    /** A qué bloque (0..10) pertenece un área real: su posición si está entre las diez primeras, o el cajón "OTRAS ÁREAS" (10). */
    private static String etiquetaDeAreaEnBaseDeDatos(List<String> areasAsignadas, String areaReal) {
        String area = areaReal == null || areaReal.isBlank() ? "SIN ÁREA" : areaReal;
        int indice = areasAsignadas.indexOf(area);
        return (indice >= 0 && indice < 10) ? area : "OTRAS ÁREAS";
    }

    // ------------------------------------------------------------------
    // Información
    // ------------------------------------------------------------------

    private static void hojaDeInformacion(XSSFWorkbook libro, ExportarCaracterizacionDeAusentismo.Resultado resultado,
                                          LocalDate hoy, List<String> areasAsignadas) {
        XSSFSheet hoja = libro.createSheet("Información");
        hoja.setColumnWidth(0, 28000);
        insertarImagen(hoja, "imagenes/recuca_logo_filiados.png", 0, 0, 685, 92);
        CellStyle ajustado = libro.createCellStyle();
        ajustado.setWrapText(true);
        ajustado.setVerticalAlignment(VerticalAlignment.TOP);

        StringBuilder areas = new StringBuilder();
        for (int i = 0; i < Math.min(10, areasAsignadas.size()); i++) {
            if (i > 0) areas.append(", ");
            areas.append((char) ('A' + i)).append("=").append(areasAsignadas.get(i));
        }
        if (areasAsignadas.size() > 10) {
            areas.append(" · OTRAS ÁREAS=").append(areasAsignadas.size() - 10).append(" área(s) más");
        }

        List<String> lineas = List.of(
                "ANÁLISIS ESTADÍSTICO DE AUSENTISMO LABORAL — " + resultado.anio(),
                "Generado el " + hoy + ". " + resultado.filas().size() + " novedades aprobadas del año.",
                "",
                "Asignación de áreas a letras, recalculada en cada exportación por frecuencia de eventos de "
                        + "causa médica (la de más eventos es \"A\"): " + (areas.isEmpty() ? "sin eventos de causa "
                        + "médica este año" : areas),
                "",
                "Esta hoja de cálculo reconstruye el formato RGH-008 con datos reales del sistema. \"Base de "
                        + "Datos\" lleva las doce novedades del sistema (el 360 completo de la empresa: "
                        + "vacaciones, permisos, licencias, ausencia injustificada, capacitación, sanción "
                        + "disciplinaria y las tres causas médicas). Solo \"Indicadores por Causa Médica\" y sus "
                        + "gráficas de índices siguen limitados a las tres causas médicas que exige el artículo 30 "
                        + "de la Resolución 0312 de 2019 (A.T., E.L., A.C. - E.G.), igual que el formato original, "
                        + "porque sus fórmulas son índices legales (frecuencia, severidad) que solo tienen "
                        + "significado para esas causas. La vista general de todos los tipos está en \"Resumen "
                        + "General de Novedades\" y sus dos gráficas.",
                "",
                "N° total de trabajadores (N.T.T.) y horas-hombre trabajadas (H.H.T.) se calculan automáticamente: "
                        + "empleados activos del mes, y H.H.T. = N.T.T. × 8 horas × días hábiles (lunes a viernes) "
                        + "del mes.",
                "",
                "Un hallazgo en su archivo original: la columna \"COSTOS ASEGURADOS A.C. - E.G.\" de \"Base de "
                        + "Datos\" no tenía fórmula (valores sueltos, pegados). Para las filas que este sistema "
                        + "genera se usó la fórmula que el propio formato documenta en \"Instrucciones Formato\" "
                        + "(EPS cubre 66% desde el día 4 de incapacidad).",
                "",
                "Todavía no calculado: la categoría del diagnóstico contra el catálogo CIE-10 (en el archivo "
                        + "original esa columna se llenaba a mano, no por fórmula, así que queda en blanco aquí "
                        + "también).",
                "",
                "Este archivo contiene datos personales y de salud (código de diagnóstico, entidad expedidora, "
                        + "salario), tratados bajo la Ley 1581 de 2012. La descarga queda registrada en la "
                        + "bitácora de auditoría.");

        int n = 6; // deja las primeras filas libres para el logo
        for (String linea : lineas) {
            Row fila = hoja.createRow(n++);
            Cell celda = fila.createCell(0);
            celda.setCellValue(linea);
            celda.setCellStyle(ajustado);
            if (!linea.isBlank()) {
                fila.setHeightInPoints(14f * (1 + linea.length() / 90));
            }
        }
    }

    // ------------------------------------------------------------------
    // Instrucciones Formato (texto estático del formato original, RGH-008)
    // ------------------------------------------------------------------

    // Texto VERBATIM del archivo original (incluye las dos filas — PERIODO DE INCAPACIDAD INICIAL/FINAL
    // y "(NORMA ANSI Z 16)" — y los siete campos completos de cada uno de los ocho indicadores, que la
    // versión anterior de este export resumía en una sola línea). El alto de cada fila no viene
    // precalculado: {@link #hojaDeInstrucciones} lo estima del largo real del texto.
    private static final List<String> INSTRUCCIONES = List.of(
            "INSTRUCCIONES PARA DILIGENCIAR EL FORMATO ANÁLISIS ESTADÍSTICO DE AUSENTISMO LABORAL",
            "",
            "El AUSENTISMO LABORAL: Es la suma de los períodos en los que los empleados de una organización no "
                    + "están en el trabajo según lo programado, con o sin justificación (NTC 3793).",
            "NOMBRE O RAZÓN SOCIAL DE LA EMPRESA: Ingrese el nombre o razón social de la empresa en la hoja "
                    + "\"Base de Datos\", la hoja de cálculo lo proyectará en las demás hojas del libro.",
            "MES DEL EVENTO: Seleccione el mes donde se presentó el evento que generó ausencia.",
            "ÁREA: Asigne el nombre respectivo del área a cada una de las letras, estas van de la \"A\" a la "
                    + "\"J\".  Por ejemplo, A = Corte, B = Doblado, etc. y seleccione entonces el área donde labora "
                    + "el trabajador que presentó el evento que generó ausencia.  Tenga en cuenta que la plantilla "
                    + "está diseñada para discriminar diez áreas de la \"A\" a la \"J\" y un espacio opcional "
                    + "denominado \"OTRAS ÁREAS\", para asignarle a esta las áreas menos relevantes, bien sea por "
                    + "un reducido numero de trabajadores o de ausencias, etc.  Otra manera de hacerlo es "
                    + "situarse en la hoja \"Base de Datos\" y buscar la celda \"A2023\" para cambiar las opciones "
                    + "predeterminadas realizando el remplazo, una vez termine en esta hoja, es necesario "
                    + "realizarlo también en la hoja \"Indicadores por Causa Médica comenzando en la celda A8\".",
            "TIPO DE EVENTO (A.T., E.L., A.C. - E.G.): Seleccione el tipo de evento que generó ausencia.",
            "ACCIDENTE DE TRABAJO (A.T.): Todo suceso repentino que sobrevenga por causa o con ocasión del "
                    + "trabajo, y que produzca en el trabajador una lesión orgánica, una perturbación funcional o "
                    + "psiquiátrica, una invalidez o la muerte.\n"
                    + "Aquel que se produce durante la ejecución de órdenes del empleador o contratante, durante "
                    + "la ejecución de una labor bajo su autoridad, aun fuera del lugar y horas de trabajo.\n"
                    + "El que se produzca durante el traslado de trabajadores o contratistas desde su residencia "
                    + "a los lugares de trabajo o viceversa, cuando el transporte lo suministre el empleador.\n"
                    + "El ocurrido durante el ejercicio de la función sindical.\n"
                    + "(Ley 1562 de 2012, Ministerio de Trabajo).",
            "ENFERMEDAD LABORAL (E.L.): La contraída como resultado de la exposición a factores de riesgo "
                    + "inherentes a la actividad laboral o del medio en el que el trabajador se ha visto obligado "
                    + "a trabajar.  El Gobierno Nacional, determinará, en forma periódica, las enfermedades que "
                    + "se consideren como laborales y en los casos en que una enfermedad no figure en la tabla "
                    + "de enfermedades laborales, pero se demuestre la relación de causalidad con los factores "
                    + "de riesgo ocupacionales será reconocida como enfermedad laboral, conforme lo establecido "
                    + "en las normas legales vigentes.\n"
                    + "(Ley 1562 de 2012, Ministerio de Trabajo).",
            "ACCIDENTE COMÚN (A.C.): Evento de salud repentino no relacionado con el trabajo, incluye sucesos "
                    + "en el hogar, vía pública, recreativos, entre otros.  (NTC 3793).",
            "ENFERMEDAD GENERAL (E.G.): Todo estado patológico que no esté considerado como enfermedad "
                    + "profesional.  (NTC 3793).",
            "DÍAS DE INCAPACIDAD: Número de días calendario durante los cuales el trabajador está inhabilitado "
                    + "para laborar según concepto expedido por el médico de la EPS.  Para el cálculo de "
                    + "índices, cuando los días de incapacidad médica de un caso determinado difieran con los "
                    + "días cargados, se tomará únicamente el valor más alto de los dos.  (NTC 3701).",
            "PERIODO DE INCAPACIDAD INICIAL: Ingrese la fecha donde comienza la incapacidad expedida por el "
                    + "medico de la EPS.",
            "PERIODO DE INCAPACIDAD FINAL: Ingrese la fecha donde termina la incapacidad expedida por el "
                    + "medico de la EPS.",
            "PRORROGA: Ingrese el número de días expedido en una incapacidad posterior a la inicial, por la "
                    + "misma enfermedad o lesión, o por otra que tenga relación directa con ésta, así se trate "
                    + "de código diferente y en el caso de EG, siempre y cuando entre una y otra no haya una "
                    + "interrupción mayor a treinta (30) días calendario. (Decreto 770 de 1975).",
            "DÍAS CARGADOS: Ingrese el número de días que se cargan o asignan a una lesión ocasionada por un "
                    + "Accidente de Trabajo o Enfermedad Profesional siempre que la lesión origine muerte, "
                    + "invalidez o incapacidad permanente parcial.  Los días cargados se utilizan solamente "
                    + "para el cálculo de los índices de severidad como un estimativo de la pérdida real "
                    + "causada.  (NTC 3701).",
            "(NORMA ANSI Z 16)",
            "CÓDIGO DE DIAGNOSTICO Y DESCRIPCIÓN: Ingrese el código de diagnostico que aparece en la "
                    + "incapacidad expedida por el médico, en la celda siguiente se evidenciará la descripción "
                    + "de la categoría o grupo al que se asigna la condición de salud, esto con el fin de "
                    + "establecer posibles conexiones entre las causas del ausentismo con la exposición "
                    + "laboral, de salud pública y ambiental.",
            "N° TOTAL DE TRABAJADORES: Ingrese el número promedio de trabajadores por mes en la hoja "
                    + "\"Indicadores por Causa Médica\"",
            "HORAS HOMBRE TRABAJADAS: Ingrese el numero de horas hombre trabajadas por mes en la hoja "
                    + "\"Indicadores por Causa Médica\".  Estas se obtienen mediante la sumatoria de las horas "
                    + "que cada trabajador efectivamente laboró durante el periodo evaluado, incluyendo horas "
                    + "extras y cualquier periodo suplementario.\n"
                    + "HHT: (XT x HTD x DTM) + NHE - NHA\n"
                    + "HHT: Número de horas hombre trabajadas\n"
                    + "XT: Número promedio de trabajadores\n"
                    + "HTD: Número de horas hombre trabajadas al día\n"
                    + "DTM: Días trabajados en el mes\n"
                    + "NHE: Número total de horas extras y otro tiempo suplementario laborado durante el mes\n"
                    + "NHA: Número total de horas de ausentismo durante el mes\n"
                    + "(NTC 3701).",
            "SALARIO BASE: Ingrese el salario base mensual devengado por el trabajador.",
            "COSTOS ASEGURADOS A.T.: La hoja de calculo realiza la operación para determinar el valor del "
                    + "pago de la incapacidad temporal por parte de la ARL desde el segundo día con un "
                    + "cubrimiento del 100%.",
            "COSTOS ASEGURADOS A.C. - E.G.: La hoja de calculo realiza la operación para determinar el valor "
                    + "del pago de la incapacidad temporal por parte de la EPS desde el cuarto día con un "
                    + "cubrimiento del 66%.",
            "COSTOS ASUMIDOS A.T.: La hoja de calculo realiza la operación para determinar el valor del pago "
                    + "de la incapacidad temporal por parte de la empresa (el primer día de incapacidad).",
            "COSTOS ASUMIDOS A.C. - E.G.: La hoja de calculo realiza la operación para determinar el valor "
                    + "del pago de la incapacidad temporal por parte de la empresa (los tres primeros días de "
                    + "incapacidad).",
            "",
            "INDICADORES DE IMPACTO: Miden los cambios en el fenómeno intervenido.",
            "TASA DE ACCIDENTALIDAD (T.A.)",
            "Definición: Expresa la relación porcentual existente entre los accidentes de trabajo y el "
                    + "promedio de trabajadores por mes.",
            "Interpretación: Porcentaje (%) de trabajadores que presentaron accidente de trabajo en el "
                    + "periodo evaluado.",
            "Método de cálculo: T.A.: (N° de A.T. en el mes/N° de promedio de trabajadores en el mes) x 100",
            "Fuente de la información para el cálculo: Servicios en línea ARL SURA para el numerador y el "
                    + "denominador.",
            "Periodicidad del reporte: Mensual.",
            "Personas que deben conocer el resultado:",
            "",
            "ÍNDICE DE FRECUENCIA DE ACCIDENTE DE TRABAJO (I.F. A.T.):",
            "Definición: Es la relación entre el número total de accidentes de trabajo, con y sin "
                    + "incapacidad, registrados en un periodo y el total de horas hombre trabajadas durante el "
                    + "periodo considerado multiplicado por K.  Esta constante es igual a 240.000 y resulta de "
                    + "multiplicar 100 trabajadores que laboran 48 horas semanales por 50 semanas que tiene el "
                    + "año.",
            "Interpretación: Número de eventos de accidente de trabajo ocurridos en el periodo evaluado por "
                    + "cada 100 trabajadores de tiempo completo.",
            "Método de cálculo: I.F. A.T.: (N° de A.T. en el mes/HHT en el mes) K",
            "Fuente de la información para el cálculo: Servicios en línea ARL SURA para el numerador.",
            "Periodicidad del reporte: Mensual.",
            "Personas que deben conocer el resultado:",
            "",
            "ÍNDICE DE SEVERIDAD (I.S. A.T.)",
            "Definición: Es la relación entre el número de días perdidos y cargados por los accidentes "
                    + "durante un periodo y el total de horas hombre trabajadas durante el periodo considerado "
                    + "multiplicado por K.  Esta constante es igual a 240.000 y resulta de multiplicar 100 "
                    + "trabajadores que laboran 48 horas semanales por 50 semanas que tiene el año.",
            "Interpretación: Número de días de incapacidad por accidente de trabajo ocurridos en el periodo "
                    + "evaluado por cada 100 trabajadores de tiempo completo.",
            "Método de cálculo: I.S. A.T.: (N° de días perdidos o cargados en el mes/HHT en el mes) K",
            "Fuente de la información para el cálculo: Servicios en línea ARL SURA para el numerador.",
            "Periodicidad del reporte: Mensual.",
            "Personas que deben conocer el resultado:",
            "",
            "ÍNDICE DE LESIONES INCAPACITANTES (I.L.I. A.T.)",
            "Definición: Corresponde a la relación entre los índices de frecuencia y severidad de Accidentes "
                    + "de Trabajo con incapacidad. Es un índice global del comportamiento de lesiones "
                    + "incapacitantes, que no tiene unidades. ",
            "Interpretación: Su utilidad radica en la comparabilidad entre diferentes secciones de la misma "
                    + "empresa, con ella misma en diferentes periodos, con diferentes empresa o con el sector "
                    + "económico a la que pertenece.",
            "Método de cálculo: I.L.I. A.T.: (I.F. A.T.) (I.S. A.T.)/1000 ",
            "Fuente de la información para el cálculo: Índice de Frecuencia (I.F. A.T.) e índice de "
                    + "Severidad (I.S. A.T.)",
            "Periodicidad del reporte: Mensual.",
            "Personas que deben conocer el resultado:",
            "",
            "PROPORCIÓN DE INCIDENCIA GENERAL DE ENFERMEDAD LABORAL (P.I.G. E.L.)",
            "Definición: Expresa la relación porcentual existente entre los casos nuevos de cualquier tipo "
                    + "de enfermedad laboral y el promedio de trabajadores por mes.",
            "Interpretación:  Porcentaje (%) de trabajadores que presentaron casos nuevos de enfermedad "
                    + "laboral en el periodo evaluado.",
            "Método de cálculo: P.I.G. E.L.: (N° de casos nuevos de E.L. en el mes/N° de promedio de "
                    + "trabajadores en el mes) x 100",
            "Fuente de la información para el cálculo: Servicios en línea ARL SURA para el numerador y el "
                    + "denominador.",
            "Periodicidad del reporte: Mensual.",
            "Personas que deben conocer el resultado:",
            "",
            "PROPORCIÓN DE PREVALENCIA GENERAL DE ENFERMEDAD LABORAL (P.P.G. E.L.)",
            "Definición: Expresa la relación porcentual existente entre los casos nuevos y antiguos de "
                    + "cualquier tipo de enfermedad laboral y el promedio de trabajadores en un periodo de "
                    + "tiempo determinado.",
            "Interpretación:  Porcentaje (%) de trabajadores que presentaron casos nuevos y antiguos de "
                    + "enfermedad laboral en el periodo evaluado.",
            "Método de cálculo: P.P.G. E.L.: (N° de casos nuevos y antiguos de E.L. en un periodo de tiempo "
                    + "determinado/N° de promedio de trabajadores en el mismo periodo de tiempo determinado) x "
                    + "100",
            "Fuente de la información para el cálculo: Servicios en línea ARL SURA para el numerador y el "
                    + "denominador.",
            "Periodicidad del reporte: Mensual.",
            "Personas que deben conocer el resultado:",
            "",
            "PROPORCIÓN DE INCIDENCIA GENERAL DE ACCIDENTE COMÚN O ENFERMEDAD GENERAL (P.I.G. A.C. E.G.)",
            "Definición: Expresa la relación porcentual existente entre los casos nuevos de cualquier tipo "
                    + "de accidente común o enfermedad general y el promedio de trabajadores por mes.",
            "Interpretación:  Porcentaje (%) de trabajadores que presentaron casos nuevos de accidente común "
                    + "o enfermedad general en el periodo evaluado.",
            "Método de cálculo: P.I.G. A.C. E.G.: (N° de casos nuevos de A.C. E.G. en el mes/N° de promedio "
                    + "de trabajadores en el mes) x 100",
            "Fuente de la información para el cálculo:",
            "Periodicidad del reporte: Mensual.",
            "Personas que deben conocer el resultado:",
            "",
            "PROPORCIÓN DE PREVALENCIA GENERAL DE ACCIDENTE COMÚN O ENFERMEDAD GENERAL (P.P.G. A.C. E.G.)",
            "Definición: Expresa la relación porcentual existente entre los casos nuevos y antiguos de "
                    + "cualquier tipo de accidente común o enfermedad general y el promedio de trabajadores en "
                    + "un periodo de tiempo determinado.",
            "Interpretación:  Porcentaje (%) de trabajadores que presentaron casos nuevos y antiguos de "
                    + "accidente común o enfermedad general en el periodo evaluado.",
            "Método de cálculo: P.P.G. A.C. E.G.: (N° de casos nuevos y antiguos de A.C. E.G. en un periodo "
                    + "de tiempo determinado/N° de promedio de trabajadores en el mismo periodo de tiempo "
                    + "determinado) x 100",
            "Fuente de la información para el cálculo:",
            "Periodicidad del reporte: Mensual.",
            "Personas que deben conocer el resultado:");

    // Líneas de {@link #INSTRUCCIONES} que son título de sección (del documento, de "INDICADORES DE
    // IMPACTO" o de cada uno de los ocho indicadores): van en negrita con una línea debajo, para que
    // el texto se lea como bloques separados en vez de un solo bloque corrido.
    private static final java.util.Set<String> TITULOS_SECCION_INSTRUCCIONES = java.util.Set.of(
            "(NORMA ANSI Z 16)",
            "INDICADORES DE IMPACTO: Miden los cambios en el fenómeno intervenido.",
            "TASA DE ACCIDENTALIDAD (T.A.)",
            "ÍNDICE DE FRECUENCIA DE ACCIDENTE DE TRABAJO (I.F. A.T.):",
            "ÍNDICE DE SEVERIDAD (I.S. A.T.)",
            "ÍNDICE DE LESIONES INCAPACITANTES (I.L.I. A.T.)",
            "PROPORCIÓN DE INCIDENCIA GENERAL DE ENFERMEDAD LABORAL (P.I.G. E.L.)",
            "PROPORCIÓN DE PREVALENCIA GENERAL DE ENFERMEDAD LABORAL (P.P.G. E.L.)",
            "PROPORCIÓN DE INCIDENCIA GENERAL DE ACCIDENTE COMÚN O ENFERMEDAD GENERAL (P.I.G. A.C. E.G.)",
            "PROPORCIÓN DE PREVALENCIA GENERAL DE ACCIDENTE COMÚN O ENFERMEDAD GENERAL (P.P.G. A.C. E.G.)");

    // Los siete campos de cada indicador repiten estos mismos encabezados: con sangría se ven como
    // una ficha bajo el título del indicador, no como más líneas sueltas del mismo bloque.
    private static final List<String> PREFIJOS_SUBCAMPO_INSTRUCCIONES = List.of(
            "Definición:", "Interpretación:", "Método de cálculo:",
            "Fuente de la información para el cálculo:", "Periodicidad del reporte:",
            "Personas que deben conocer el resultado:");

    private static void hojaDeInstrucciones(XSSFWorkbook libro) {
        XSSFSheet hoja = libro.createSheet("Instrucciones Formato");
        int anchoColumna = 32000; // ancho holgado: el original usaba una columna angosta (12
        hoja.setColumnWidth(0, anchoColumna); // caracteres) con filas altísimas, y se veía amontonado.

        CellStyle cuerpo = libro.createCellStyle();
        cuerpo.setWrapText(true);
        cuerpo.setVerticalAlignment(VerticalAlignment.TOP);

        CellStyle cuerpoIndentado = libro.createCellStyle();
        cuerpoIndentado.setWrapText(true);
        cuerpoIndentado.setVerticalAlignment(VerticalAlignment.TOP);
        cuerpoIndentado.setIndention((short) 1);

        Font fuenteTitulo = libro.createFont();
        fuenteTitulo.setBold(true);
        fuenteTitulo.setFontHeightInPoints((short) 11);
        CellStyle titulo = libro.createCellStyle();
        titulo.setWrapText(true);
        titulo.setVerticalAlignment(VerticalAlignment.TOP);
        titulo.setFont(fuenteTitulo);
        titulo.setBorderBottom(BorderStyle.THIN);

        Font fuenteTituloPrincipal = libro.createFont();
        fuenteTituloPrincipal.setBold(true);
        fuenteTituloPrincipal.setFontHeightInPoints((short) 13);
        CellStyle tituloPrincipal = libro.createCellStyle();
        tituloPrincipal.setWrapText(true);
        tituloPrincipal.setVerticalAlignment(VerticalAlignment.CENTER);
        tituloPrincipal.setFont(fuenteTituloPrincipal);
        tituloPrincipal.setBorderBottom(BorderStyle.MEDIUM);

        for (int n = 0; n < INSTRUCCIONES.size(); n++) {
            String linea = INSTRUCCIONES.get(n);
            Row fila = hoja.createRow(n);
            Cell celda = fila.createCell(0);
            celda.setCellValue(linea);

            float alto;
            if (n == 0) {
                celda.setCellStyle(tituloPrincipal);
                alto = 28f;
            } else if (linea.isBlank()) {
                celda.setCellStyle(cuerpo);
                alto = 12f; // separador entre secciones: un respiro, no una fila casi invisible.
            } else if (TITULOS_SECCION_INSTRUCCIONES.contains(linea)) {
                celda.setCellStyle(titulo);
                alto = altoEstimadoInstruccion(linea, anchoColumna) + 6f;
            } else if (empiezaConSubcampoDeIndicador(linea)) {
                celda.setCellStyle(cuerpoIndentado);
                alto = altoEstimadoInstruccion(linea, anchoColumna);
            } else {
                celda.setCellStyle(cuerpo);
                alto = altoEstimadoInstruccion(linea, anchoColumna);
            }
            fila.setHeightInPoints(alto);

            // Las dos figuras de referencia de la Norma ANSI Z16 (para "DÍAS CARGADOS" en casos de
            // invalidez/muerte) van ancladas en esta fila, igual que en el archivo original: se
            // fuerza su alto para que las imágenes quepan sin tapar el texto que sigue.
            if (linea.equals("(NORMA ANSI Z 16)")) {
                fila.setHeightInPoints(370f);
                insertarImagen(hoja, "imagenes/ansi_z16_tabla_cargos.png", 0, n, 320, 482);
                insertarImagen(hoja, "imagenes/ansi_z16_figura_mano_pie.png", 4, n, 301, 482);
            }
        }
    }

    private static boolean empiezaConSubcampoDeIndicador(String linea) {
        for (String prefijo : PREFIJOS_SUBCAMPO_INSTRUCCIONES) {
            if (linea.startsWith(prefijo)) return true;
        }
        return false;
    }

    /** Estima cuántas líneas visuales ocupa un texto envuelto en una columna de este ancho, línea por
     * línea de verdad (\n) y luego por envoltura dentro de cada una, para no dejar el texto ni
     * recortado (alto insuficiente) ni con un hueco en blanco enorme (alto de sobra). */
    private static float altoEstimadoInstruccion(String texto, int anchoColumnaUnidades) {
        int charsPorLinea = Math.max(20, Math.round((anchoColumnaUnidades / 256f) * 0.8f));
        int totalLineas = 0;
        for (String segmento : texto.split("\n", -1)) {
            totalLineas += segmento.isEmpty() ? 1 : (int) Math.ceil(segmento.length() / (double) charsPorLinea);
        }
        return totalLineas * 14f + 6f;
    }

    // ------------------------------------------------------------------
    // Catálogo de tipos
    // ------------------------------------------------------------------

    private static void hojaDeCatalogoDeTipos(Workbook libro) {
        Sheet hoja = libro.createSheet("Catálogo de tipos");
        CellStyle estiloEncabezado = estiloDeEncabezado(libro);

        List<String> encabezados = List.of("CÓDIGO", "TIPO DE AUSENTISMO", "CAUSA MÉDICA (RGH-008)");
        Row encabezado = hoja.createRow(0);
        for (int i = 0; i < encabezados.size(); i++) {
            Cell c = encabezado.createCell(i);
            c.setCellValue(encabezados.get(i));
            c.setCellStyle(estiloEncabezado);
        }

        int n = 1;
        for (TipoDeNovedad tipo : TipoDeNovedad.values()) {
            Row fila = hoja.createRow(n++);
            fila.createCell(0).setCellValue(tipo.codigo());
            fila.createCell(1).setCellValue(ETIQUETAS.get(tipo));
            fila.createCell(2).setCellValue(TipoDeNovedad.CAUSA_MEDICA.contains(tipo) ? "Sí" : "No");
        }

        hoja.createFreezePane(0, 1);
        hoja.setAutoFilter(new CellRangeAddress(0, n - 1, 0, encabezados.size() - 1));
        for (int i = 0; i < encabezados.size(); i++) {
            hoja.autoSizeColumn(i);
        }
    }

    // ------------------------------------------------------------------
    // Detalle de novedades (todos los tipos)
    // ------------------------------------------------------------------

    private static final List<String> ENCABEZADOS_DETALLE = List.of(
            "MES DEL EVENTO", "NOMBRE TRABAJADOR", "CÉDULA TRABAJADOR", "CARGO", "ÁREA",
            "CÓDIGO", "TIPO DE AUSENTISMO", "FECHA INICIO", "FECHA FIN",
            "DÍAS HÁBILES", "DÍAS TOTALES", "REMUNERADA", "ENTIDAD EXPEDIDORA", "OBSERVACIONES");

    private static void hojaDeDetalle(Workbook libro, List<FilaDeCaracterizacion> filas) {
        Sheet hoja = libro.createSheet("Detalle de novedades");
        CellStyle estiloEncabezado = estiloDeEncabezado(libro);

        Row encabezado = hoja.createRow(0);
        for (int i = 0; i < ENCABEZADOS_DETALLE.size(); i++) {
            Cell c = encabezado.createCell(i);
            c.setCellValue(ENCABEZADOS_DETALLE.get(i));
            c.setCellStyle(estiloEncabezado);
        }

        int n = 1;
        for (FilaDeCaracterizacion f : filas) {
            Row fila = hoja.createRow(n++);
            int c = 0;
            texto(fila, c++, MESES.get(f.fechaInicio().getMonthValue() - 1));
            texto(fila, c++, f.nombreEmpleado());
            texto(fila, c++, f.cedula());
            texto(fila, c++, f.cargo());
            texto(fila, c++, f.area());
            texto(fila, c++, f.tipo().codigo());
            texto(fila, c++, ETIQUETAS.get(f.tipo()));
            texto(fila, c++, f.fechaInicio().toString());
            texto(fila, c++, f.fechaFin().toString());
            numero(fila, c++, f.diasHabiles());
            numero(fila, c++, f.diasTotales());
            texto(fila, c++, f.remunerada() ? "Sí" : "No");
            texto(fila, c++, f.entidadExpedidora());
            texto(fila, c, f.motivo());
        }

        hoja.createFreezePane(0, 1);
        hoja.setAutoFilter(new CellRangeAddress(0, Math.max(n - 1, 1), 0, ENCABEZADOS_DETALLE.size() - 1));
        for (int i = 0; i < ENCABEZADOS_DETALLE.size(); i++) {
            hoja.autoSizeColumn(i);
            if (hoja.getColumnWidth(i) > 12000) {
                hoja.setColumnWidth(i, 12000);
            }
        }
    }

    // ------------------------------------------------------------------
    // Base de Datos (las doce novedades — el 360 completo, no solo causa médica)
    // ------------------------------------------------------------------

    private static final List<String> ENCABEZADOS_BD = List.of(
            "MES DEL EVENTO", "NOMBRE TRABAJADOR", "CEDULA TRABAJADOR", "CARGO", "ÁREA",
            "TIPO DE EVENTO (A.T., E.L., E.G.)", "PERIODO DE INCAPACIDAD", "",
            "DÍAS DE INCAPACIDAD", "PRORROGA", "TOTAL DÍAS DE INCAPACIDAD", "DÍAS CARGADOS",
            "DÍAS DE INCAPACIDAD O DÍAS CARGADOS", "CÓDIGO DIAGNOSTICO",
            "DESCRIPCIÓN DE LA CATEGORÍA DE LA CONDICIÓN DE SALUD", "OBSERVACIONES",
            "SALARIO BASE", "SALARIO BASE DÍA", "DÍAS ASEGURADOS A.T.", "DÍAS ASEGURADOS E.G. - A.C. (1)",
            "DÍAS ASEGURADOS E.G. - A.C. (2)", "DÍAS ASEGURADOS E.G. - A.C. (3)", "COSTOS ASEGURADOS A.T.",
            "COSTOS ASEGURADOS A.C. - E.G.", "DÍAS ASUMIDOS A.T.", "DÍAS ASUMIDOS E.G. - A.C.",
            "COSTOS ASUMIDOS A.T.", "COSTOS ASUMIDOS A.C. - E.G.");

    /**
     * Los tres textos de causa médica deben quedar EXACTOS: "Indicadores por Causa Medica" los
     * compara letra por letra con COUNTIFS/SUMIFS. Los demás tipos no tienen ese compromiso, así que
     * usan la misma etiqueta descriptiva del catálogo (ver {@link #ETIQUETAS}).
     */
    private static String tipoDeEventoBd(TipoDeNovedad tipo) {
        return switch (tipo) {
            case ACCIDENTE_DE_TRABAJO -> "A.T.";
            case ENFERMEDAD_LABORAL -> "E.L.";
            case INCAPACIDAD_DE_ORIGEN_COMUN -> "A.C. - E.G.";
            default -> ETIQUETAS.get(tipo);
        };
    }

    private static void hojaDeBaseDeDatos(XSSFWorkbook libro, List<FilaDeCaracterizacion> todasLasFilas,
                                          CellStyle estiloFecha, List<String> areasAsignadas) {
        XSSFSheet hoja = libro.createSheet("Base de Datos");
        CellStyle estiloEncabezado = estiloConColor(libro, 150, 150, 150, true);
        estiloEncabezado.setAlignment(HorizontalAlignment.CENTER);

        // Mismo formato que el archivo original para toda celda de dinero (SALARIO BASE, SALARIO BASE
        // DÍA y los cuatro COSTOS ASEGURADOS/ASUMIDOS): sin esto quedan en "General", números sueltos
        // sin signo de pesos ni separador de miles.
        CellStyle estiloMoneda = libro.createCellStyle();
        estiloMoneda.setDataFormat(libro.getCreationHelper().createDataFormat().getFormat("$ #,##0"));

        // La fila 1 necesita su propia altura, igual que en el original (85.5pt): si se queda con el
        // alto por omisión (mucho más bajo), el logo (insertarImagen más abajo) tiene que ocupar varias
        // filas para caber y termina montado sobre el título de la fila 2.
        hoja.createRow(0).setHeightInPoints(85.5f);

        // Fila 2 del original: título grande (Arial 14, negrita, centrado) en una celda combinada
        // A2:X5 — las filas 2 a 5 son del título, no están en blanco por descuido. El logo ocupa la
        // fila 1 (insertarImagen más abajo) y el encabezado real empieza en BD_PRIMERA_FILA_DATOS-2.
        Font fuenteTituloBd = libro.createFont();
        fuenteTituloBd.setFontName("Arial");
        fuenteTituloBd.setFontHeightInPoints((short) 14);
        fuenteTituloBd.setBold(true);
        CellStyle estiloTituloBd = libro.createCellStyle();
        estiloTituloBd.setFont(fuenteTituloBd);
        estiloTituloBd.setAlignment(HorizontalAlignment.CENTER);
        estiloTituloBd.setVerticalAlignment(VerticalAlignment.CENTER);
        Row filaTitulo = hoja.createRow(1);
        Cell celdaTitulo = filaTitulo.createCell(0);
        celdaTitulo.setCellValue("ANÁLISIS ESTADÍSTICO DEL AUSENTISMO LABORAL POR CAUSA MÉDICA");
        celdaTitulo.setCellStyle(estiloTituloBd);
        // El título deja libres las dos últimas columnas (antes ocupaba las 25) para el bloque de
        // control de documento (CÓDIGO/VERSIÓN/FECHA) que trae el formato original y faltaba acá —
        // reporte directo de Sofía con una captura del archivo original.
        int colControlEtiqueta = ENCABEZADOS_BD.size() - 2, colControlValor = ENCABEZADOS_BD.size() - 1;
        hoja.addMergedRegion(new CellRangeAddress(1, 4, 0, colControlEtiqueta - 1));
        escribirControlDeDocumento(libro, hoja, colControlEtiqueta, colControlValor);

        Row encabezado = hoja.createRow(BD_PRIMERA_FILA_DATOS - 2);
        encabezado.setHeightInPoints(30f);
        for (int i = 0; i < ENCABEZADOS_BD.size(); i++) {
            Cell c = encabezado.createCell(i);
            c.setCellValue(ENCABEZADOS_BD.get(i));
            c.setCellStyle(estiloEncabezado);
        }
        // "PERIODO DE INCAPACIDAD" combina sus dos columnas (INICIAL/FINAL van debajo, en la subfila).
        hoja.addMergedRegion(new CellRangeAddress(encabezado.getRowNum(), encabezado.getRowNum(),
                BD_PERIODO_INICIAL, BD_PERIODO_FINAL));
        Row subEncabezado = hoja.createRow(BD_PRIMERA_FILA_DATOS - 1);
        subEncabezado.setHeightInPoints(30f);
        subEncabezado.createCell(BD_PERIODO_INICIAL).setCellValue("INICIAL");
        subEncabezado.getCell(BD_PERIODO_INICIAL).setCellStyle(estiloEncabezado);
        subEncabezado.createCell(BD_PERIODO_FINAL).setCellValue("FINAL");
        subEncabezado.getCell(BD_PERIODO_FINAL).setCellStyle(estiloEncabezado);

        // A pedido directo de Sofía: "Base de Datos" ya no se limita a causa médica, lleva las doce
        // novedades (el 360 completo de la empresa). Las columnas de costos asegurados/asumidos de
        // A.T./A.C.-E.G. (fórmulas IF comparando contra esos dos textos exactos) simplemente dan 0
        // para el resto de tipos, que es lo correcto: no hay costo cubierto por ARL en unas
        // vacaciones. Los índices de "Indicadores por Causa Medica" siguen leyendo esta misma hoja
        // con COUNTIFS/SUMIFS que comparan contra "A.T."/"E.L."/"A.C. - E.G." exactos, así que no se
        // ven afectados por las filas nuevas: las ignoran igual que antes.
        int fila = BD_PRIMERA_FILA_DATOS;
        for (FilaDeCaracterizacion f : todasLasFilas) {
            Row r = hoja.createRow(fila);
            BigDecimal diasTotales = f.diasTotales() == null ? BigDecimal.ZERO : f.diasTotales();
            String areaBucket = etiquetaDeAreaEnBaseDeDatos(areasAsignadas, f.area());

            texto(r, BD_MES, MESES.get(f.fechaInicio().getMonthValue() - 1));
            texto(r, BD_NOMBRE, f.nombreEmpleado());
            texto(r, BD_CEDULA, f.cedula());
            texto(r, BD_CARGO, f.cargo());
            texto(r, BD_AREA, areaBucket);
            texto(r, BD_TIPO, tipoDeEventoBd(f.tipo()));

            Cell inicial = r.createCell(BD_PERIODO_INICIAL);
            inicial.setCellValue(f.fechaInicio());
            inicial.setCellStyle(estiloFecha);
            Cell finalCelda = r.createCell(BD_PERIODO_FINAL);
            finalCelda.setCellValue(f.fechaFin());
            finalCelda.setCellStyle(estiloFecha);

            numero(r, BD_DIAS_INCAPACIDAD, diasTotales);
            // PRORROGA queda en blanco: RECUCA no distingue la incapacidad inicial de su prórroga todavía.
            numero(r, BD_TOTAL_DIAS, diasTotales);
            numero(r, BD_DIAS_CARGADOS, diasTotales); // Sin casos de invalidez/muerte registrados todavía (ANSI Z16).
            numero(r, BD_DIAS_O_CARGADOS, diasTotales);
            texto(r, BD_CODIGO_DIAGNOSTICO, f.codigoEnfermedad());
            // DESCRIPCIÓN DE LA CATEGORÍA: en blanco a propósito — tampoco es una fórmula en el archivo
            // original, se llena a mano leyendo la incapacidad (ver "Información").
            texto(r, BD_OBSERVACIONES, f.motivo());
            numero(r, BD_SALARIO_BASE, f.salarioBase(), estiloMoneda);

            String filaExcel = String.valueOf(fila + 1);
            String q = celda(fila, BD_SALARIO_BASE), fCol = celda(fila, BD_TIPO), k = celda(fila, BD_TOTAL_DIAS),
                    r18 = celda(fila, BD_SALARIO_DIA), s = celda(fila, BD_DIAS_ASEG_AT),
                    t = celda(fila, BD_DIAS_ASEG_ACEG_1), u = celda(fila, BD_DIAS_ASEG_ACEG_2),
                    v = celda(fila, BD_DIAS_ASEG_ACEG_3), y = celda(fila, BD_DIAS_ASUM_AT),
                    z = celda(fila, BD_DIAS_ASUM_ACEG);
            formula(r, BD_SALARIO_DIA, q + "/30", estiloMoneda);
            formula(r, BD_DIAS_ASEG_AT, "IF(" + fCol + "=\"A.T.\"," + k + "-1,0)");
            formula(r, BD_DIAS_ASEG_ACEG_1, "IF(" + fCol + "=\"A.C. - E.G.\"," + k + ",0)");
            formula(r, BD_DIAS_ASEG_ACEG_2, "IF(" + t + "<=3,0," + t + ")");
            formula(r, BD_DIAS_ASEG_ACEG_3, "IF(" + u + "=0,0," + u + "-3)");
            formula(r, BD_COSTOS_ASEG_AT, s + "*" + r18, estiloMoneda);
            // Hallazgo documentado en "Información": en el archivo real esta columna no es fórmula.
            formula(r, BD_COSTOS_ASEG_ACEG, v + "*(" + r18 + "*0.66)", estiloMoneda);
            formula(r, BD_DIAS_ASUM_AT, "IF(" + fCol + "=\"A.T.\",(" + k + "+1)-" + k + ",0)");
            formula(r, BD_DIAS_ASUM_ACEG, t + "-" + v);
            formula(r, BD_COSTOS_ASUM_AT, y + "*" + r18, estiloMoneda);
            formula(r, BD_COSTOS_ASUM_ACEG, z + "*" + r18, estiloMoneda);

            fila++;
        }

        hoja.createFreezePane(0, BD_PRIMERA_FILA_DATOS);
        for (int i = 0; i < ENCABEZADOS_BD.size(); i++) {
            hoja.autoSizeColumn(i);
            if (hoja.getColumnWidth(i) > 9000) hoja.setColumnWidth(i, 9000);
        }
        // Columnas de cálculo intermedio, ocultas también en el archivo original: solo los totales
        // ("COSTOS ASEGURADOS"/"COSTOS ASUMIDOS") importan a quien lee, no los pasos para llegar a ellos.
        for (int col : List.of(BD_DIAS_ASEG_AT, BD_DIAS_ASEG_ACEG_1, BD_DIAS_ASEG_ACEG_2, BD_DIAS_ASEG_ACEG_3,
                BD_DIAS_ASUM_AT, BD_DIAS_ASUM_ACEG)) {
            hoja.setColumnHidden(col, true);
        }
        tablaYGraficasDeCausaMedica(hoja);

        // El logo va al final, con los anchos de columna ya definitivos: resize() calcula a partir de
        // los anchos de columna vigentes al insertar, y antes de este punto seguían en su valor por
        // omisión (hallazgo de prueba: el mismo logo salía más ancho si se insertaba al principio).
        // Arriba a la izquierda, como en "Información": las filas 0 a BD_PRIMERA_FILA_DATOS-2 están en
        // blanco en todas las columnas (el encabezado real empieza en BD_PRIMERA_FILA_DATOS-2), así que
        // no tapa nada. Antes quedaba anclado en BD_COSTOS_ASEG_AT (columna W), lejos del borde donde
        // de verdad se ve como un banner.
        insertarImagen(hoja, "imagenes/recuca_logo_filiados.png", 0, 0, 685, 92);
    }

    /**
     * Bloque de control de documento (CÓDIGO/VERSIÓN/FECHA) del formato RGH-008, esquina superior
     * derecha de "Base de Datos" — el dato identifica la VERSIÓN DEL FORMATO, no la fecha de esta
     * exportación en particular, así que va fijo igual que el código RGH-008.
     */
    private static void escribirControlDeDocumento(XSSFWorkbook libro, XSSFSheet hoja, int colEtiqueta, int colValor) {
        CellStyle estiloEtiqueta = estiloConColor(libro, 255, 255, 255, true);
        CellStyle estiloValor = estiloConColor(libro, 255, 255, 255, false);
        CellStyle estiloValorFecha = estiloConColor(libro, 255, 255, 255, false);
        estiloValorFecha.setDataFormat(libro.getCreationHelper().createDataFormat().getFormat("m/d/yyyy"));

        Object[][] filasControl = {
                {"CÓDIGO", "RGH-008"}, {"VERSIÓN", "003-C"}, {"FECHA", LocalDate.of(2024, 3, 15)}};
        for (int i = 0; i < filasControl.length; i++) {
            Row fila = hoja.getRow(2 + i) != null ? hoja.getRow(2 + i) : hoja.createRow(2 + i);
            Cell etiqueta = fila.createCell(colEtiqueta);
            etiqueta.setCellValue((String) filasControl[i][0]);
            etiqueta.setCellStyle(estiloEtiqueta);
            Cell valor = fila.createCell(colValor);
            if (filasControl[i][1] instanceof LocalDate fecha) {
                valor.setCellValue(fecha);
                valor.setCellStyle(estiloValorFecha);
            } else {
                valor.setCellValue((String) filasControl[i][1]);
                valor.setCellStyle(estiloValor);
            }
        }
    }

    /**
     * Tabla y par de gráficas de "AUSENTISMO POR CAUSA MEDICA" (columnas AE:AG, filas 18-20 de Excel)
     * que el archivo original trae a la derecha de la tabla principal, con un hallazgo igual al ya
     * documentado de "COSTOS ASEGURADOS A.C. - E.G.": ahí los números están pegados a mano (AT: 1
     * evento/3 días, EC-AC: 2 eventos/220 días), no en fórmula. Para los archivos que este sistema
     * genera se calculan con fórmulas reales (COUNTIF/SUMIF) contra la propia "Base de Datos", igual
     * que el resto de totales de causa médica.
     */
    private static void tablaYGraficasDeCausaMedica(XSSFSheet hoja) {
        CellStyle estiloEncabezado = estiloDeEncabezado(hoja.getWorkbook());
        Row encabezado = hoja.createRow(BD_PEQ_TABLA_FILA_ENCABEZADO);
        texto(encabezado, BD_PEQ_TABLA_COL_ORIGEN, "ORIGENCDE INCAPACIDAD");
        texto(encabezado, BD_PEQ_TABLA_COL_CANTIDAD, "CANTIDAD");
        texto(encabezado, BD_PEQ_TABLA_COL_DIAS, "DIAS DE INCAPACIDAD");
        for (int col : List.of(BD_PEQ_TABLA_COL_ORIGEN, BD_PEQ_TABLA_COL_CANTIDAD, BD_PEQ_TABLA_COL_DIAS)) {
            encabezado.getCell(col).setCellStyle(estiloEncabezado);
        }

        String rangoTipo = rangoAbsoluto(BD_TIPO);
        String rangoDias = rangoAbsoluto(BD_TOTAL_DIAS);
        escribirFilaPeqTabla(hoja, BD_PEQ_TABLA_FILA_AT, "AT", "A.T.", rangoTipo, rangoDias);
        escribirFilaPeqTabla(hoja, BD_PEQ_TABLA_FILA_ACEG, "EC-AC", "A.C. - E.G.", rangoTipo, rangoDias);

        for (int col : List.of(BD_PEQ_TABLA_COL_ORIGEN, BD_PEQ_TABLA_COL_CANTIDAD, BD_PEQ_TABLA_COL_DIAS)) {
            hoja.autoSizeColumn(col);
        }

        var categorias = XDDFDataSourcesFactory.fromStringCellRange(hoja, new CellRangeAddress(
                BD_PEQ_TABLA_FILA_AT, BD_PEQ_TABLA_FILA_ACEG, BD_PEQ_TABLA_COL_ORIGEN, BD_PEQ_TABLA_COL_ORIGEN));
        var valoresCantidad = XDDFDataSourcesFactory.fromNumericCellRange(hoja, new CellRangeAddress(
                BD_PEQ_TABLA_FILA_AT, BD_PEQ_TABLA_FILA_ACEG, BD_PEQ_TABLA_COL_CANTIDAD, BD_PEQ_TABLA_COL_CANTIDAD));
        var valoresDias = XDDFDataSourcesFactory.fromNumericCellRange(hoja, new CellRangeAddress(
                BD_PEQ_TABLA_FILA_AT, BD_PEQ_TABLA_FILA_ACEG, BD_PEQ_TABLA_COL_DIAS, BD_PEQ_TABLA_COL_DIAS));

        // Primera gráfica (de columnas, Shape original "AH15:AM26"): una barra por categoría
        // (AT / EC-AC), dos series (cantidad de eventos, días de incapacidad).
        XSSFChart graficaColumnas = crearGrafico(hoja, "AUSENTISMO POR CAUSA MEDICA", 33, 14, 38, 25);
        XDDFCategoryAxis ejeXCol = graficaColumnas.createCategoryAxis(AxisPosition.BOTTOM);
        XDDFValueAxis ejeYCol = graficaColumnas.createValueAxis(AxisPosition.LEFT);
        ejeYCol.setCrosses(AxisCrosses.AUTO_ZERO);
        XDDFBarChartData dataCol = (XDDFBarChartData) graficaColumnas.createData(ChartTypes.BAR, ejeXCol, ejeYCol);
        dataCol.setBarDirection(BarDirection.COL);
        dataCol.addSeries(categorias, valoresCantidad).setTitle("CANTIDAD", null);
        dataCol.addSeries(categorias, valoresDias).setTitle("DIAS DE INCAPACIDAD", null);
        graficaColumnas.plot(dataCol);

        // Segunda gráfica (de barras horizontales, Shape original "AF14:AK27"): la misma tabla
        // transpuesta — una serie por categoría (AT / EC-AC) contra "CANTIDAD"/"DIAS DE INCAPACIDAD"
        // como categorías del eje. En el archivo original nunca le cambiaron el título por omisión de
        // Excel ("Título del gráfico"); se deja igual para no quitarle nada a lo que ya trae.
        var categoriasTranspuestas = XDDFDataSourcesFactory.fromStringCellRange(hoja, new CellRangeAddress(
                BD_PEQ_TABLA_FILA_ENCABEZADO, BD_PEQ_TABLA_FILA_ENCABEZADO,
                BD_PEQ_TABLA_COL_CANTIDAD, BD_PEQ_TABLA_COL_DIAS));
        var valoresAt = XDDFDataSourcesFactory.fromNumericCellRange(hoja, new CellRangeAddress(
                BD_PEQ_TABLA_FILA_AT, BD_PEQ_TABLA_FILA_AT, BD_PEQ_TABLA_COL_CANTIDAD, BD_PEQ_TABLA_COL_DIAS));
        var valoresEcac = XDDFDataSourcesFactory.fromNumericCellRange(hoja, new CellRangeAddress(
                BD_PEQ_TABLA_FILA_ACEG, BD_PEQ_TABLA_FILA_ACEG, BD_PEQ_TABLA_COL_CANTIDAD, BD_PEQ_TABLA_COL_DIAS));
        XSSFChart graficaBarras = crearGrafico(hoja, "Título del gráfico", 31, 13, 36, 26);
        XDDFCategoryAxis ejeXBar = graficaBarras.createCategoryAxis(AxisPosition.BOTTOM);
        XDDFValueAxis ejeYBar = graficaBarras.createValueAxis(AxisPosition.LEFT);
        ejeYBar.setCrosses(AxisCrosses.AUTO_ZERO);
        XDDFBarChartData dataBar = (XDDFBarChartData) graficaBarras.createData(ChartTypes.BAR, ejeXBar, ejeYBar);
        dataBar.setBarDirection(BarDirection.BAR);
        dataBar.addSeries(categoriasTranspuestas, valoresAt).setTitle("AT", null);
        dataBar.addSeries(categoriasTranspuestas, valoresEcac).setTitle("EC-AC", null);
        graficaBarras.plot(dataBar);
    }

    private static void escribirFilaPeqTabla(XSSFSheet hoja, int fila, String etiqueta, String tipoBd,
                                             String rangoTipo, String rangoDias) {
        Row r = hoja.createRow(fila);
        texto(r, BD_PEQ_TABLA_COL_ORIGEN, etiqueta);
        r.createCell(BD_PEQ_TABLA_COL_CANTIDAD).setCellFormula("COUNTIF(" + rangoTipo + ",\"" + tipoBd + "\")");
        r.createCell(BD_PEQ_TABLA_COL_DIAS).setCellFormula(
                "SUMIF(" + rangoTipo + ",\"" + tipoBd + "\"," + rangoDias + ")");
    }

    // ------------------------------------------------------------------
    // Indicadores por Causa Médica
    // ------------------------------------------------------------------

    private static XSSFSheet hojaDeIndicadores(XSSFWorkbook libro, ExportarCaracterizacionDeAusentismo.Resultado resultado,
                                               List<String> areasAsignadas) {
        XSSFSheet hoja = libro.createSheet("Indicadores por Causa Medica");
        CellStyle estiloEncabezado = estiloConColor(libro, 184, 204, 228, true);
        CellStyle negrita = estiloConColor(libro, 51, 51, 153, true);

        Row titulo = hoja.createRow(0);
        titulo.createCell(0).setCellValue(
                "ANÁLISIS ESTADÍSTICO DEL AUSENTISMO LABORAL POR CAUSA MÉDICA — " + resultado.anio());
        CellStyle estiloTitulo = libro.createCellStyle();
        Font fuenteTitulo = libro.createFont();
        fuenteTitulo.setBold(true);
        fuenteTitulo.setFontHeightInPoints((short) 12);
        estiloTitulo.setFont(fuenteTitulo);
        titulo.getCell(0).setCellStyle(estiloTitulo);

        Row encabezado = hoja.createRow(IND_HEADER);
        encabezado.createCell(IND_COL_VARIABLE).setCellValue("PERIODO / VARIABLES");
        encabezado.createCell(IND_COL_CODIGO).setCellValue("CÓD.");
        for (int m = 0; m < 12; m++) {
            encabezado.createCell(IND_COL_ENERO + m).setCellValue(MESES.get(m));
        }
        encabezado.createCell(IND_COL_TOTAL).setCellValue("TOTAL ANUAL");
        for (int c = 0; c <= IND_COL_TOTAL; c++) {
            Cell existente = encabezado.getCell(c);
            if (existente != null) existente.setCellStyle(estiloEncabezado);
        }

        escribirFilaHeadcount(hoja, IND_NTT, resultado);
        escribirFilaHHT(hoja, IND_HHT, IND_NTT, resultado);

        for (int b = 0; b < IND_NUM_BLOQUES; b++) {
            int filaLetra = IND_AREA_BASE + b * IND_BLOQUE_TAMANO;
            Row filaArea = hoja.createRow(filaLetra);
            filaArea.createCell(IND_COL_VARIABLE).setCellValue(etiquetaDeBloque(areasAsignadas, b));
            filaArea.getCell(IND_COL_VARIABLE).setCellStyle(negrita);

            String areaCriterio = celda(filaLetra, IND_COL_VARIABLE);
            escribirFilaCountifs(hoja, filaLetra + 1, "N° DE ACCIDENTES DE TRABAJO (A.T.) ÁREA " + (b + 1), "A.T.",
                    areaCriterio, "\"A.T.\"");
            escribirFilaSumifs(hoja, filaLetra + 2, "N° DE DÍAS DE INCAPACIDAD POR A.T.", "D.I.",
                    areaCriterio, "\"A.T.\"", BD_TOTAL_DIAS);
            escribirFilaSumifs(hoja, filaLetra + 3, "N° DE DÍAS DE INCAPACIDAD O DÍAS CARGADOS POR A.T.", "D.I. O D.C.",
                    areaCriterio, "\"A.T.\"", BD_DIAS_O_CARGADOS);
            escribirFilaCountifs(hoja, filaLetra + 4, "N° DE ENFERMEDADES LABORALES (E.L.)", "E.L.",
                    areaCriterio, "\"E.L.\"");
            escribirFilaSumifs(hoja, filaLetra + 5, "N° DE DÍAS DE INCAPACIDAD POR E.L.", "D.I.",
                    areaCriterio, "\"E.L.\"", BD_TOTAL_DIAS);
            escribirFilaSumifs(hoja, filaLetra + 6, "N° DE DÍAS DE INCAPACIDAD O DÍAS CARGADOS POR E.L.", "D.I. O D.C.",
                    areaCriterio, "\"E.L.\"", BD_DIAS_O_CARGADOS);
            escribirFilaCountifs(hoja, filaLetra + 7, "N° DE A.C. O E.G.", "A.C. - E.G.",
                    areaCriterio, "\"A.C. - E.G.\"");
            escribirFilaSumifs(hoja, filaLetra + 8, "N° DE DÍAS DE INCAPACIDAD POR A.C. - E.G.", "D.I.",
                    areaCriterio, "\"A.C. - E.G.\"", BD_TOTAL_DIAS);
        }

        escribirFilaSumaDeBloques(hoja, IND_TOTAL_AT_CUENTA, "N° TOTAL DE ACCIDENTES DE TRABAJO (A.T.)", "A.T.", 1);
        escribirFilaSumaDeBloques(hoja, IND_TOTAL_AT_DIAS, "N° TOTAL DE DÍAS DE INCAPACIDAD POR A.T.", "D.I.", 2);
        escribirFilaSumaDeBloques(hoja, IND_TOTAL_AT_DIAS_O_CARGADOS,
                "N° TOTAL DE DÍAS DE INCAPACIDAD O DÍAS CARGADOS POR A.T.", "D.I. O D.C.", 3);
        escribirFilaSumaDeBloques(hoja, IND_TOTAL_EL_CUENTA, "N° TOTAL DE ENFERMEDADES LABORALES (E.L.)", "E.L.", 4);
        escribirFilaSumaDeBloques(hoja, IND_TOTAL_EL_DIAS, "N° TOTAL DE DÍAS DE INCAPACIDAD POR E.L.", "D.I.", 5);
        escribirFilaSumaDeBloques(hoja, IND_TOTAL_EL_DIAS_O_CARGADOS,
                "N° TOTAL DE DÍAS DE INCAPACIDAD O DÍAS CARGADOS POR E.L.", "D.I. O D.C.", 6);
        escribirFilaSumaDeBloques(hoja, IND_TOTAL_ACEG_CUENTA,
                "N° TOTAL DE A.C. O E.G.", "A.C. - E.G.", 7);
        escribirFilaSumaDeBloques(hoja, IND_TOTAL_ACEG_DIAS,
                "N° TOTAL DE DÍAS DE INCAPACIDAD POR A.C. - E.G.", "D.I.", 8);

        escribirFilaSumaSimple(hoja, IND_TOTAL_EVENTOS, "N° TOTAL DE EVENTOS POR CAUSAS RELACIONADAS CON LA SALUD",
                List.of(IND_TOTAL_AT_CUENTA, IND_TOTAL_EL_CUENTA, IND_TOTAL_ACEG_CUENTA));
        escribirFilaSumaSimple(hoja, IND_TOTAL_DIAS_SALUD,
                "N° TOTAL DE DÍAS DE INCAPACIDAD POR CAUSAS RELACIONADAS CON LA SALUD",
                List.of(IND_TOTAL_AT_DIAS, IND_TOTAL_EL_DIAS, IND_TOTAL_ACEG_DIAS));
        escribirFilaSumaSimple(hoja, IND_TOTAL_DIAS_O_CARG_AT_EL,
                "N° TOTAL DE DÍAS DE INCAPACIDAD O DÍAS CARGADOS POR A.T. Y E.L.",
                List.of(IND_TOTAL_AT_DIAS_O_CARGADOS, IND_TOTAL_EL_DIAS_O_CARGADOS));

        escribirIndicePorcentaje(hoja, IND_TA, "TASA DE ACCIDENTALIDAD (T.A.)", "T.A.", IND_TOTAL_AT_CUENTA, IND_NTT);
        escribirIndiceK(hoja, IND_IF_AT, "ÍNDICE DE FRECUENCIA DE ACCIDENTE DE TRABAJO (I.F. A.T.)", "I.F. A.T.",
                IND_TOTAL_AT_CUENTA, IND_HHT);
        escribirIndiceK(hoja, IND_IS_AT, "ÍNDICE DE SEVERIDAD DE ACCIDENTE DE TRABAJO (I.S. A.T.)", "I.S. A.T.",
                IND_TOTAL_AT_DIAS_O_CARGADOS, IND_HHT);
        escribirIndiceILI(hoja, IND_ILI_AT, IND_IF_AT, IND_IS_AT);
        escribirIndicePorcentaje(hoja, IND_PIG_EL, "PROPORCIÓN DE INCIDENCIA GENERAL DE E.L. (P.I.G.)", "P.I.G. E.L.",
                IND_TOTAL_EL_CUENTA, IND_NTT);
        escribirIndicePorcentaje(hoja, IND_PPG_EL, "PROPORCIÓN DE PREVALENCIA GENERAL DE E.L. (P.P.G.)", "P.P.G. E.L.",
                IND_TOTAL_EL_CUENTA, IND_NTT);
        escribirIndicePorcentaje(hoja, IND_PIG_ACEG, "PROPORCIÓN DE INCIDENCIA A.C. - E.G. (P.I.G.)", "P.I.G. A.C.-E.G.",
                IND_TOTAL_ACEG_CUENTA, IND_NTT);
        escribirIndicePorcentaje(hoja, IND_PPG_ACEG, "PROPORCIÓN DE PREVALENCIA A.C. - E.G. (P.P.G.)", "P.P.G. A.C.-E.G.",
                IND_TOTAL_ACEG_CUENTA, IND_NTT);
        escribirIndicePorcentaje(hoja, IND_PIG_EVENTOS,
                "PROPORCIÓN DE INCIDENCIA DE EVENTOS POR CAUSAS RELACIONADAS CON LA SALUD", "P.I.G.",
                IND_TOTAL_EVENTOS, IND_NTT);

        // Mismo azul que el encabezado, para las filas de totales e indicadores (igual que el archivo original).
        for (int f = IND_TOTAL_AT_CUENTA; f <= IND_PIG_EVENTOS; f++) {
            Row filaExistente = hoja.getRow(f);
            if (filaExistente == null) continue;
            for (int c = IND_COL_VARIABLE; c <= IND_COL_CODIGO; c++) {
                Cell celda = filaExistente.getCell(c);
                if (celda != null) celda.setCellStyle(estiloEncabezado);
            }
        }

        hoja.createFreezePane(2, IND_HEADER + 1);
        for (int c = 0; c <= IND_COL_TOTAL; c++) {
            hoja.autoSizeColumn(c);
        }
        hoja.setColumnWidth(IND_COL_VARIABLE, Math.min(Math.max(hoja.getColumnWidth(IND_COL_VARIABLE), 9000), 20000));
        return hoja;
    }

    private static void escribirFilaHeadcount(Sheet hoja, int numeroFila,
                                              ExportarCaracterizacionDeAusentismo.Resultado resultado) {
        Row fila = hoja.createRow(numeroFila);
        fila.createCell(IND_COL_VARIABLE).setCellValue("N° TOTAL DE TRABAJADORES");
        fila.createCell(IND_COL_CODIGO).setCellValue("N.T.T.");
        for (int m = 0; m < 12; m++) {
            YearMonth mes = YearMonth.of(resultado.anio(), m + 1);
            long activos = resultado.activosPorMes().getOrDefault(mes, 0L);
            fila.createCell(IND_COL_ENERO + m).setCellValue(activos);
        }
        fila.createCell(IND_COL_TOTAL).setCellFormula(
                "ROUND(AVERAGE(" + rango(numeroFila, IND_COL_ENERO, IND_COL_ENERO + 11) + "),0)");
    }

    private static void escribirFilaHHT(Sheet hoja, int numeroFila, int filaNTT,
                                        ExportarCaracterizacionDeAusentismo.Resultado resultado) {
        Row fila = hoja.createRow(numeroFila);
        fila.createCell(IND_COL_VARIABLE).setCellValue(
                "N° TOTAL DE HORAS HOMBRE TRABAJADAS (HHT = N.T.T. × 8h × días hábiles)");
        fila.createCell(IND_COL_CODIGO).setCellValue("H.H.T.");
        for (int m = 0; m < 12; m++) {
            int diasHabiles = diasHabilesDelMes(resultado.anio(), m + 1);
            fila.createCell(IND_COL_ENERO + m)
                    .setCellFormula(celda(filaNTT, IND_COL_ENERO + m) + "*" + HORAS_POR_DIA + "*" + diasHabiles);
        }
        fila.createCell(IND_COL_TOTAL).setCellFormula("SUM(" + rango(numeroFila, IND_COL_ENERO, IND_COL_ENERO + 11) + ")");
    }

    /** COUNTIFS por mes, área y tipo, leyendo "Base de Datos" — igual mecanismo que el archivo original. */
    private static void escribirFilaCountifs(Sheet hoja, int numeroFila, String etiqueta, String codigo,
                                             String areaCriterio, String tipoCriterio) {
        Row fila = hoja.createRow(numeroFila);
        fila.createCell(IND_COL_VARIABLE).setCellValue(etiqueta);
        fila.createCell(IND_COL_CODIGO).setCellValue(codigo);
        String rangoMes = "'Base de Datos'!" + rangoAbsoluto(BD_MES);
        String rangoArea = "'Base de Datos'!" + rangoAbsoluto(BD_AREA);
        String rangoTipo = "'Base de Datos'!" + rangoAbsoluto(BD_TIPO);
        for (int m = 0; m < 12; m++) {
            String mesCriterio = celda(IND_HEADER, IND_COL_ENERO + m);
            fila.createCell(IND_COL_ENERO + m).setCellFormula(
                    "COUNTIFS(" + rangoMes + "," + mesCriterio + "," + rangoArea + "," + areaCriterio + ","
                            + rangoTipo + "," + tipoCriterio + ")");
        }
        fila.createCell(IND_COL_TOTAL).setCellFormula("SUM(" + rango(numeroFila, IND_COL_ENERO, IND_COL_ENERO + 11) + ")");
    }

    /** SUMIFS por mes, área y tipo, sobre la columna de "Base de Datos" indicada. */
    private static void escribirFilaSumifs(Sheet hoja, int numeroFila, String etiqueta, String codigo,
                                           String areaCriterio, String tipoCriterio, int columnaBd) {
        Row fila = hoja.createRow(numeroFila);
        fila.createCell(IND_COL_VARIABLE).setCellValue(etiqueta);
        fila.createCell(IND_COL_CODIGO).setCellValue(codigo);
        String rangoSuma = "'Base de Datos'!" + rangoAbsoluto(columnaBd);
        String rangoMes = "'Base de Datos'!" + rangoAbsoluto(BD_MES);
        String rangoArea = "'Base de Datos'!" + rangoAbsoluto(BD_AREA);
        String rangoTipo = "'Base de Datos'!" + rangoAbsoluto(BD_TIPO);
        for (int m = 0; m < 12; m++) {
            String mesCriterio = celda(IND_HEADER, IND_COL_ENERO + m);
            fila.createCell(IND_COL_ENERO + m).setCellFormula(
                    "SUMIFS(" + rangoSuma + "," + rangoMes + "," + mesCriterio + "," + rangoArea + ","
                            + areaCriterio + "," + rangoTipo + "," + tipoCriterio + ")");
        }
        fila.createCell(IND_COL_TOTAL).setCellFormula("SUM(" + rango(numeroFila, IND_COL_ENERO, IND_COL_ENERO + 11) + ")");
    }

    /** Fila de total de empresa: suma, mes a mes, la misma posición relativa dentro de cada uno de los once bloques. */
    private static void escribirFilaSumaDeBloques(Sheet hoja, int numeroFila, String etiqueta, String codigo,
                                                  int desplazamientoEnBloque) {
        Row fila = hoja.createRow(numeroFila);
        fila.createCell(IND_COL_VARIABLE).setCellValue(etiqueta);
        fila.createCell(IND_COL_CODIGO).setCellValue(codigo);
        for (int m = 0; m < 12; m++) {
            int columna = IND_COL_ENERO + m;
            List<String> referencias = new ArrayList<>();
            for (int b = 0; b < IND_NUM_BLOQUES; b++) {
                int filaBloque = IND_AREA_BASE + b * IND_BLOQUE_TAMANO + desplazamientoEnBloque;
                referencias.add(celda(filaBloque, columna));
            }
            fila.createCell(columna).setCellFormula("SUM(" + String.join(",", referencias) + ")");
        }
        fila.createCell(IND_COL_TOTAL).setCellFormula("SUM(" + rango(numeroFila, IND_COL_ENERO, IND_COL_ENERO + 11) + ")");
    }

    private static void escribirFilaSumaSimple(Sheet hoja, int numeroFila, String etiqueta, List<Integer> filas) {
        Row fila = hoja.createRow(numeroFila);
        fila.createCell(IND_COL_VARIABLE).setCellValue(etiqueta);
        for (int m = 0; m <= 12; m++) {
            int columna = IND_COL_ENERO + m;
            List<String> referencias = filas.stream().map(f -> celda(f, columna)).toList();
            fila.createCell(columna).setCellFormula("SUM(" + String.join(",", referencias) + ")");
        }
    }

    private static void escribirIndicePorcentaje(Sheet hoja, int numeroFila, String etiqueta, String codigo,
                                                 int filaNumerador, int filaDenominador) {
        Row fila = hoja.createRow(numeroFila);
        fila.createCell(IND_COL_VARIABLE).setCellValue(etiqueta);
        fila.createCell(IND_COL_CODIGO).setCellValue(codigo);
        for (int m = 0; m <= 12; m++) {
            int columna = IND_COL_ENERO + m;
            String num = celda(filaNumerador, columna);
            String den = celda(filaDenominador, columna);
            fila.createCell(columna).setCellFormula("IFERROR((" + num + "/" + den + ")*100,0)");
        }
    }

    private static void escribirIndiceK(Sheet hoja, int numeroFila, String etiqueta, String codigo,
                                        int filaNumerador, int filaHHT) {
        Row fila = hoja.createRow(numeroFila);
        fila.createCell(IND_COL_VARIABLE).setCellValue(etiqueta);
        fila.createCell(IND_COL_CODIGO).setCellValue(codigo);
        for (int m = 0; m <= 12; m++) {
            int columna = IND_COL_ENERO + m;
            String num = celda(filaNumerador, columna);
            String hht = celda(filaHHT, columna);
            fila.createCell(columna).setCellFormula("IFERROR((" + num + "/" + hht + ")*" + K_INDICE + ",0)");
        }
    }

    private static void escribirIndiceILI(Sheet hoja, int numeroFila, int filaIF, int filaIS) {
        Row fila = hoja.createRow(numeroFila);
        fila.createCell(IND_COL_VARIABLE).setCellValue("ÍNDICE DE LESIONES INCAPACITANTES DE A.T. (I.L.I. A.T.)");
        fila.createCell(IND_COL_CODIGO).setCellValue("I.L.I. A.T.");
        for (int m = 0; m <= 12; m++) {
            int columna = IND_COL_ENERO + m;
            fila.createCell(columna).setCellFormula(
                    "(" + celda(filaIF, columna) + "*" + celda(filaIS, columna) + ")/1000");
        }
    }

    private static int diasHabilesDelMes(int anio, int mes) {
        YearMonth ym = YearMonth.of(anio, mes);
        int total = 0;
        for (int d = 1; d <= ym.lengthOfMonth(); d++) {
            DayOfWeek dia = LocalDate.of(anio, mes, d).getDayOfWeek();
            if (dia != DayOfWeek.SATURDAY && dia != DayOfWeek.SUNDAY) total++;
        }
        return total;
    }

    // ------------------------------------------------------------------
    // Hojas de gráficos (T.A., I.F. A.T., I.S. A.T., I.L.I. A.T., P.I.G./P.P.G.)
    // ------------------------------------------------------------------

    private static void hojaDeIndiceSimple(XSSFWorkbook libro, XSSFSheet hojaIndicadores, String nombreHoja,
                                           String tituloSerie, int filaIndicadores, boolean esPorcentaje) {
        XSSFSheet hoja = libro.createSheet(nombreHoja);
        XSSFChart chart = crearGrafico(hoja, nombreHoja, 0, 0, 14, 25);
        agregarLineChart(chart, hojaIndicadores, List.of(new Serie(tituloSerie, filaIndicadores)), esPorcentaje);
    }

    private static void hojaDeTresSeries(XSSFWorkbook libro, XSSFSheet hojaIndicadores, String nombreHoja,
                                         String titulo, int filaAt, int filaEl, int filaAceg) {
        XSSFSheet hoja = libro.createSheet(nombreHoja);
        XSSFChart chart = crearGrafico(hoja, titulo, 0, 0, 14, 25);
        agregarBarChart(chart, hojaIndicadores, List.of(
                new Serie("A.T.", filaAt), new Serie("E.L.", filaEl), new Serie("A.C. - E.G.", filaAceg)));
    }

    private static void hojaDeRelacion(XSSFWorkbook libro, XSSFSheet hojaIndicadores, String nombreHoja,
                                       String etiquetaTipo, int filaEventos, int filaDias) {
        XSSFSheet hoja = libro.createSheet(nombreHoja);
        XSSFChart chart = crearGrafico(hoja, "RELACIÓN " + etiquetaTipo + " - DÍAS PERDIDOS", 0, 0, 14, 25);
        agregarLineChart(chart, hojaIndicadores, List.of(
                new Serie("N° de eventos " + etiquetaTipo, filaEventos),
                new Serie("N° de días perdidos " + etiquetaTipo, filaDias)), false);
    }

    private static void hojaDeDistribucionPorAreas(XSSFWorkbook libro, XSSFSheet hojaIndicadores,
                                                   List<String> areasAsignadas) {
        XSSFSheet hoja = libro.createSheet("Distribución A.T. por Áreas");
        XSSFChart chart = crearGrafico(hoja, "N° DE ACCIDENTES DE TRABAJO (A.T.) POR ÁREA", 0, 0, 16, 28);
        List<Serie> series = new ArrayList<>();
        for (int b = 0; b < IND_NUM_BLOQUES; b++) {
            int filaLetra = IND_AREA_BASE + b * IND_BLOQUE_TAMANO;
            series.add(new Serie(etiquetaDeBloque(areasAsignadas, b), filaLetra + 1));
        }
        agregarBarChart(chart, hojaIndicadores, series);
    }

    // ------------------------------------------------------------------
    // Resumen General de Novedades (las doce, no solo causa médica)
    // ------------------------------------------------------------------

    private static final int RG_COL_CODIGO = 0, RG_COL_TIPO = 1, RG_COL_ENERO = 2, RG_COL_TOTAL = RG_COL_ENERO + 12;
    private static final int RG_NUM_TIPOS = TipoDeNovedad.values().length;
    private static final int RG_FILA_HEADER = 0, RG_FILA_SECCION_EVENTOS = 1, RG_FILA_EVENTOS_BASE = 2,
            RG_FILA_SECCION_DIAS = RG_FILA_EVENTOS_BASE + RG_NUM_TIPOS + 1, RG_FILA_DIAS_BASE = RG_FILA_SECCION_DIAS + 1;

    /**
     * Eventos y días totales por tipo de novedad, mes a mes — mismo mecanismo (COUNTIFS/SUMIFS contra
     * "Base de Datos", un mes de la propia fila de encabezado como criterio) que usa "Indicadores por
     * Causa Médica" para A.T./E.L./A.C.-E.G., pero aquí para las doce novedades y sin filtrar por área:
     * a pedido de Doña Gloria, que las novedades que no son causa médica (vacaciones, permisos, etc.)
     * también se vean desglosadas por mes, no solo en el total anual que esta hoja traía antes.
     */
    private static XSSFSheet hojaDeResumenGeneral(XSSFWorkbook libro) {
        XSSFSheet hoja = libro.createSheet("Resumen General de Novedades");
        CellStyle estiloEncabezado = estiloConColor(libro, 184, 204, 228, true);
        CellStyle negrita = estiloConColor(libro, 51, 51, 153, true);

        Row encabezado = hoja.createRow(RG_FILA_HEADER);
        encabezado.createCell(RG_COL_CODIGO).setCellValue("CÓDIGO");
        encabezado.createCell(RG_COL_TIPO).setCellValue("TIPO DE NOVEDAD");
        for (int m = 0; m < 12; m++) {
            encabezado.createCell(RG_COL_ENERO + m).setCellValue(MESES.get(m));
        }
        encabezado.createCell(RG_COL_TOTAL).setCellValue("TOTAL ANUAL");
        for (int c = RG_COL_CODIGO; c <= RG_COL_TOTAL; c++) {
            encabezado.getCell(c).setCellStyle(estiloEncabezado);
        }

        Row seccionEventos = hoja.createRow(RG_FILA_SECCION_EVENTOS);
        Cell etiquetaEventos = seccionEventos.createCell(RG_COL_TIPO);
        etiquetaEventos.setCellValue("EVENTOS POR TIPO DE NOVEDAD Y MES");
        etiquetaEventos.setCellStyle(negrita);

        int n = 0;
        for (TipoDeNovedad tipo : TipoDeNovedad.values()) {
            escribirFilaEventosPorMes(hoja, RG_FILA_EVENTOS_BASE + n, tipo);
            n++;
        }

        Row seccionDias = hoja.createRow(RG_FILA_SECCION_DIAS);
        Cell etiquetaDias = seccionDias.createCell(RG_COL_TIPO);
        etiquetaDias.setCellValue("DÍAS TOTALES POR TIPO DE NOVEDAD Y MES");
        etiquetaDias.setCellStyle(negrita);

        n = 0;
        for (TipoDeNovedad tipo : TipoDeNovedad.values()) {
            escribirFilaDiasPorMes(hoja, RG_FILA_DIAS_BASE + n, tipo);
            n++;
        }

        hoja.createFreezePane(2, RG_FILA_HEADER + 1);
        for (int c = RG_COL_CODIGO; c <= RG_COL_TOTAL; c++) {
            hoja.autoSizeColumn(c);
        }
        return hoja;
    }

    /** COUNTIFS por mes y tipo (sin área): cuenta las doce novedades, no solo las tres de causa médica. */
    private static void escribirFilaEventosPorMes(Sheet hoja, int numeroFila, TipoDeNovedad tipo) {
        Row fila = hoja.createRow(numeroFila);
        fila.createCell(RG_COL_CODIGO).setCellValue(tipo.codigo());
        fila.createCell(RG_COL_TIPO).setCellValue(ETIQUETAS.get(tipo));
        String rangoMes = "'Base de Datos'!" + rangoAbsoluto(BD_MES);
        String rangoTipo = "'Base de Datos'!" + rangoAbsoluto(BD_TIPO);
        String criterio = "\"" + tipoDeEventoBd(tipo) + "\"";
        for (int m = 0; m < 12; m++) {
            String mesCriterio = celda(RG_FILA_HEADER, RG_COL_ENERO + m);
            fila.createCell(RG_COL_ENERO + m).setCellFormula(
                    "COUNTIFS(" + rangoMes + "," + mesCriterio + "," + rangoTipo + "," + criterio + ")");
        }
        fila.createCell(RG_COL_TOTAL).setCellFormula("SUM(" + rango(numeroFila, RG_COL_ENERO, RG_COL_ENERO + 11) + ")");
    }

    /** SUMIFS por mes y tipo (sin área), sobre "TOTAL DÍAS DE INCAPACIDAD" de "Base de Datos". */
    private static void escribirFilaDiasPorMes(Sheet hoja, int numeroFila, TipoDeNovedad tipo) {
        Row fila = hoja.createRow(numeroFila);
        fila.createCell(RG_COL_CODIGO).setCellValue(tipo.codigo());
        fila.createCell(RG_COL_TIPO).setCellValue(ETIQUETAS.get(tipo));
        String rangoMes = "'Base de Datos'!" + rangoAbsoluto(BD_MES);
        String rangoTipo = "'Base de Datos'!" + rangoAbsoluto(BD_TIPO);
        String rangoDias = "'Base de Datos'!" + rangoAbsoluto(BD_TOTAL_DIAS);
        String criterio = "\"" + tipoDeEventoBd(tipo) + "\"";
        for (int m = 0; m < 12; m++) {
            String mesCriterio = celda(RG_FILA_HEADER, RG_COL_ENERO + m);
            fila.createCell(RG_COL_ENERO + m).setCellFormula(
                    "SUMIFS(" + rangoDias + "," + rangoMes + "," + mesCriterio + "," + rangoTipo + "," + criterio + ")");
        }
        fila.createCell(RG_COL_TOTAL).setCellFormula("SUM(" + rango(numeroFila, RG_COL_ENERO, RG_COL_ENERO + 11) + ")");
    }

    /**
     * Una serie por tipo de novedad, mes a mes — mismo mecanismo que las gráficas de tres series de
     * causa médica ({@link #hojaDeTresSeries}), generalizado a las doce novedades.
     */
    private static void hojaDeTendenciaMensualPorTipo(XSSFWorkbook libro, XSSFSheet hojaResumen, String nombreHoja,
                                                       String titulo, int primeraFilaTipo, boolean esConteoEntero) {
        XSSFSheet hoja = libro.createSheet(nombreHoja);
        XSSFChart chart = crearGrafico(hoja, titulo, 0, 0, 16, 28);
        XDDFCategoryAxis ejeX = chart.createCategoryAxis(AxisPosition.BOTTOM);
        ejeX.setTitle("Mes");
        XDDFValueAxis ejeY = chart.createValueAxis(AxisPosition.LEFT);
        ejeY.setCrosses(AxisCrosses.AUTO_ZERO);
        // Eventos es un conteo (COUNTIFS): nunca puede dar decimales, así que el eje tampoco debe
        // mostrarlos (Excel autoescala a pasos de 0.5 cuando el máximo anual es chico, p.ej. 2 o 3).
        if (esConteoEntero) {
            ejeY.setNumberFormat("0");
            ejeY.setMajorUnit(1);
        }

        var categorias = XDDFDataSourcesFactory.fromStringCellRange(
                hojaResumen, new CellRangeAddress(RG_FILA_HEADER, RG_FILA_HEADER, RG_COL_ENERO, RG_COL_ENERO + 11));

        XDDFBarChartData data = (XDDFBarChartData) chart.createData(ChartTypes.BAR, ejeX, ejeY);
        data.setBarDirection(BarDirection.COL);
        int n = 0;
        for (TipoDeNovedad tipo : TipoDeNovedad.values()) {
            int filaTipo = primeraFilaTipo + n;
            XDDFNumericalDataSource<Double> valores = XDDFDataSourcesFactory.fromNumericCellRange(
                    hojaResumen, new CellRangeAddress(filaTipo, filaTipo, RG_COL_ENERO, RG_COL_ENERO + 11));
            XDDFChartData.Series serie = data.addSeries(categorias, valores);
            serie.setTitle(ETIQUETAS.get(tipo), null);
            n++;
        }
        chart.plot(data);
    }

    private record Serie(String nombre, int filaIndicadores) {}

    private static XSSFChart crearGrafico(XSSFSheet hoja, String titulo, int col1, int fila1, int col2, int fila2) {
        // Por si se llama más de una vez en la misma hoja (como "Base de Datos", con sus dos
        // gráficas de causa médica): createDrawingPatriarch() sin este resguardo crea un drawing part
        // nuevo cada vez, igual que el hallazgo ya documentado para insertarImagen().
        XSSFDrawing dibujo = hoja.getDrawingPatriarch() != null ? hoja.getDrawingPatriarch() : hoja.createDrawingPatriarch();
        XSSFClientAnchor ancla = dibujo.createAnchor(0, 0, 0, 0, col1, fila1, col2, fila2);
        XSSFChart chart = dibujo.createChart(ancla);
        chart.setTitleText(titulo);
        chart.setTitleOverlay(false);
        XDDFChartLegend legenda = chart.getOrAddLegend();
        legenda.setPosition(LegendPosition.BOTTOM);
        return chart;
    }

    /** {@code hojaIndicadores} es donde viven los datos reales (COUNTIFS/SUMIFS); el gráfico vive en otra hoja. */
    private static void agregarLineChart(XSSFChart chart, XSSFSheet hojaIndicadores, List<Serie> series,
                                         boolean esPorcentaje) {
        XDDFCategoryAxis ejeX = chart.createCategoryAxis(AxisPosition.BOTTOM);
        ejeX.setTitle("Mes");
        XDDFValueAxis ejeY = chart.createValueAxis(AxisPosition.LEFT);
        ejeY.setCrosses(AxisCrosses.AUTO_ZERO);
        if (esPorcentaje) ejeY.setTitle("%"); else ejeY.setTitle("Valor");

        var categorias = XDDFDataSourcesFactory.fromStringCellRange(
                hojaIndicadores, new CellRangeAddress(IND_HEADER, IND_HEADER, IND_COL_ENERO, IND_COL_ENERO + 11));

        XDDFChartData data = chart.createData(ChartTypes.LINE, ejeX, ejeY);
        data.setVaryColors(false); // si no, con una sola serie Excel pone un color/leyenda por mes, no por serie.
        for (Serie s : series) {
            XDDFNumericalDataSource<Double> valores = XDDFDataSourcesFactory.fromNumericCellRange(
                    hojaIndicadores,
                    new CellRangeAddress(s.filaIndicadores(), s.filaIndicadores(), IND_COL_ENERO, IND_COL_ENERO + 11));
            XDDFChartData.Series serie = data.addSeries(categorias, valores);
            serie.setTitle(s.nombre(), null);
            if (data instanceof XDDFLineChartData lineas) {
                lineas.getSeries().forEach(se -> ((XDDFLineChartData.Series) se).setSmooth(false));
            }
        }
        chart.plot(data);
    }

    private static void agregarBarChart(XSSFChart chart, XSSFSheet hojaIndicadores, List<Serie> series) {
        XDDFCategoryAxis ejeX = chart.createCategoryAxis(AxisPosition.BOTTOM);
        ejeX.setTitle("Mes");
        XDDFValueAxis ejeY = chart.createValueAxis(AxisPosition.LEFT);
        ejeY.setCrosses(AxisCrosses.AUTO_ZERO);

        var categorias = XDDFDataSourcesFactory.fromStringCellRange(
                hojaIndicadores, new CellRangeAddress(IND_HEADER, IND_HEADER, IND_COL_ENERO, IND_COL_ENERO + 11));

        XDDFBarChartData data = (XDDFBarChartData) chart.createData(ChartTypes.BAR, ejeX, ejeY);
        data.setBarDirection(BarDirection.COL);
        data.setVaryColors(false);
        for (Serie s : series) {
            XDDFNumericalDataSource<Double> valores = XDDFDataSourcesFactory.fromNumericCellRange(
                    hojaIndicadores,
                    new CellRangeAddress(s.filaIndicadores(), s.filaIndicadores(), IND_COL_ENERO, IND_COL_ENERO + 11));
            XDDFChartData.Series serie = data.addSeries(categorias, valores);
            serie.setTitle(s.nombre(), null);
        }
        chart.plot(data);
    }

    // ------------------------------------------------------------------
    // Código del Diagnóstico (catálogo CIE-10, estático, del DANE)
    // ------------------------------------------------------------------

    private static void hojaDeCodigoDeDiagnostico(Workbook libro) {
        Sheet hoja = libro.createSheet("Código del Diagnóstico");
        CellStyle estiloEncabezado = estiloDeEncabezado(libro);
        Row encabezado = hoja.createRow(0);
        encabezado.createCell(0).setCellValue("COD_4");
        encabezado.createCell(1).setCellValue("DESCRIPCIÓN CATEGORIAS");
        encabezado.getCell(0).setCellStyle(estiloEncabezado);
        encabezado.getCell(1).setCellStyle(estiloEncabezado);

        int n = 1;
        for (String[] par : catalogoCie10()) {
            Row fila = hoja.createRow(n++);
            fila.createCell(0).setCellValue(par[0]);
            fila.createCell(1).setCellValue(par[1]);
        }
        hoja.createFreezePane(0, 1);
        hoja.setColumnWidth(0, 2500);
        hoja.setColumnWidth(1, 14000);
    }

    // El archivo (700KB, catálogo estático del DANE) se parseaba línea por línea en cada
    // exportación; con varios exports seguidos eso es I/O y parsing repetidos para un contenido que
    // nunca cambia en tiempo de ejecución (hallazgo de revisión). Se parsea una sola vez por JVM.
    private static volatile List<String[]> cacheCie10;

    private static List<String[]> catalogoCie10() {
        List<String[]> cache = cacheCie10;
        if (cache != null) return cache;
        synchronized (LibroDeCaracterizacionDeAusentismo.class) {
            if (cacheCie10 != null) return cacheCie10;
            List<String[]> filas = new ArrayList<>();
            try (InputStream in = LibroDeCaracterizacionDeAusentismo.class.getClassLoader()
                         .getResourceAsStream("datos/cie10_codigos_diagnostico.tsv")) {
                if (in != null) {
                    try (BufferedReader lector = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
                        String linea;
                        while ((linea = lector.readLine()) != null) {
                            int tab = linea.indexOf('\t');
                            if (tab < 0) continue;
                            filas.add(new String[] {linea.substring(0, tab), linea.substring(tab + 1)});
                        }
                    }
                }
            } catch (IOException e) {
                throw new UncheckedIOException("No se pudo cargar el catálogo CIE-10.", e);
            }
            cacheCie10 = filas;
            return filas;
        }
    }

    // ------------------------------------------------------------------
    // Utilidades compartidas
    // ------------------------------------------------------------------

    private static String celda(int fila, int columna) {
        return CellReference.convertNumToColString(columna) + (fila + 1);
    }

    private static String rango(int fila, int columnaInicial, int columnaFinal) {
        return celda(fila, columnaInicial) + ":" + celda(fila, columnaFinal);
    }

    /** Rango absoluto de una columna de "Base de Datos", del primer dato hasta la fila 2005 (igual que el original). */
    private static String rangoAbsoluto(int columna) {
        String col = CellReference.convertNumToColString(columna);
        return "$" + col + "$" + (BD_PRIMERA_FILA_DATOS + 1) + ":$" + col + "$" + (BD_ULTIMA_FILA_RANGO + 1);
    }

}
