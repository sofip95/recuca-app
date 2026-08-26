package co.recuca.arranque.web;

import co.recuca.empleados.aplicacion.casodeuso.DescargarPerfilSociodemografico;
import co.recuca.empleados.aplicacion.puerto.PerfilSociodemografico;
import org.apache.poi.ss.usermodel.BorderStyle;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.FillPatternType;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.HorizontalAlignment;
import org.apache.poi.ss.usermodel.IndexedColors;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * El archivo de CU-019: convierte las filas del caso de uso en un {@code .xlsx}.
 *
 * <p>Vive en la capa externa porque es formato, no negocio. El caso de uso
 * devuelve datos y no sabe que existe Excel; si lo supiera, cambiar el ancho de
 * una columna sería tocar el módulo de dominio.</p>
 *
 * <h2>Dos hojas, y la segunda no es decorativa</h2>
 *
 * <p>La primera es la tabla, limpia y sin adornos, porque quien la recibe la va a
 * filtrar y a tabular para el Programa de Vigilancia Laboral: una fila de título
 * o una celda combinada arriba rompen los filtros de Excel y obligan a limpiar el
 * archivo antes de usarlo.</p>
 *
 * <p>La segunda lleva la advertencia de protección de datos y el alcance con el
 * que se generó. Va <b>dentro del archivo</b> justamente porque el archivo se va
 * del sistema: una advertencia que solo aparezca en la pantalla de descarga se
 * queda en la pantalla, y el archivo circula por correo durante meses sin decir
 * qué contiene ni de cuándo es.</p>
 */
final class LibroDePerfilSociodemografico {

    private static final List<String> ENCABEZADOS = List.of(
            "Tipo de documento", "Número de documento", "Nombres", "Apellidos", "Edad",
            "Género", "Etnia", "Discapacidad", "Estado civil", "Lugar de residencia",
            "Tipo de vivienda", "Medio de transporte", "Nivel de escolaridad", "Nivel Sisbén",
            "Personas a cargo", "¿Cabeza de familia?", "Profesión", "Ingresos adicionales",
            "Hábitos de vida y salud", "Desplazamiento casa-trabajo", "Hobby",
            "Cargo", "Área o dependencia", "Estado del vínculo");

    private LibroDePerfilSociodemografico() {}

    static byte[] armar(DescargarPerfilSociodemografico.Resultado resultado, LocalDate hoy) {
        try (Workbook libro = new XSSFWorkbook();
             ByteArrayOutputStream salida = new ByteArrayOutputStream()) {

            hojaDeDatos(libro, resultado.filas());
            hojaDeAdvertencia(libro, resultado, hoy);

            libro.write(salida);
            return salida.toByteArray();
        } catch (IOException e) {
            // Un fallo al escribir en memoria no es una regla de negocio: es un
            // fallo del sistema, y como tal debe llegar al manejador genérico.
            throw new UncheckedIOException("No se pudo generar el archivo del perfil "
                    + "sociodemográfico.", e);
        }
    }

    private static void hojaDeDatos(Workbook libro, List<PerfilSociodemografico.Fila> filas) {
        Sheet hoja = libro.createSheet("Perfil sociodemográfico");
        CellStyle estiloEncabezado = estiloDeEncabezado(libro);

        Row encabezado = hoja.createRow(0);
        for (int i = 0; i < ENCABEZADOS.size(); i++) {
            Cell celda = encabezado.createCell(i);
            celda.setCellValue(ENCABEZADOS.get(i));
            celda.setCellStyle(estiloEncabezado);
        }

        int n = 1;
        for (PerfilSociodemografico.Fila f : filas) {
            Row fila = hoja.createRow(n++);
            int c = 0;
            texto(fila, c++, f.tipoDocumento());
            texto(fila, c++, f.numeroDocumento());
            texto(fila, c++, f.nombres());
            texto(fila, c++, f.apellidos());
            numero(fila, c++, f.edad());
            texto(fila, c++, f.genero());
            texto(fila, c++, f.etnia());
            texto(fila, c++, f.discapacidad());
            texto(fila, c++, f.estadoCivil());
            texto(fila, c++, f.ciudadResidencia());
            texto(fila, c++, f.tipoVivienda());
            texto(fila, c++, f.medioTransporte());
            texto(fila, c++, f.nivelEscolaridad());
            texto(fila, c++, f.nivelSisben());
            numero(fila, c++, f.personasACargo());
            texto(fila, c++, f.esCabezaDeFamilia() == null ? null
                    : (Boolean.TRUE.equals(f.esCabezaDeFamilia()) ? "Sí" : "No"));
            texto(fila, c++, f.profesion());
            importe(fila, c++, f.ingresosAdicionales());
            texto(fila, c++, f.habitosVidaSalud());
            texto(fila, c++, f.desplazamientoCasaTrabajo());
            texto(fila, c++, f.hobby());
            texto(fila, c++, f.cargo());
            texto(fila, c++, f.area());
            texto(fila, c, f.estado());
        }

        // Fila de encabezado fija y autofiltro: el archivo se usa filtrando y
        // ordenando, y sin esto lo primero que hace quien lo abre es ponerlos.
        hoja.createFreezePane(0, 1);
        hoja.setAutoFilter(new CellRangeAddress(0, Math.max(filas.size(), 1), 0,
                ENCABEZADOS.size() - 1));
        for (int i = 0; i < ENCABEZADOS.size(); i++) {
            hoja.autoSizeColumn(i);
            // autoSizeColumn puede dejar columnas larguísimas con los hábitos de
            // vida, que son texto libre. Se acota para que el archivo se pueda leer.
            if (hoja.getColumnWidth(i) > 12000) {
                hoja.setColumnWidth(i, 12000);
            }
        }
    }

    private static void hojaDeAdvertencia(Workbook libro,
                                          DescargarPerfilSociodemografico.Resultado resultado,
                                          LocalDate hoy) {
        Sheet hoja = libro.createSheet("Aviso de protección de datos");
        hoja.setColumnWidth(0, 24000);

        CellStyle ajustado = libro.createCellStyle();
        ajustado.setWrapText(true);
        ajustado.setVerticalAlignment(org.apache.poi.ss.usermodel.VerticalAlignment.TOP);

        List<String> lineas = List.of(
                "Perfil sociodemográfico — Recuca",
                "Generado el " + hoy + ". Alcance: " + resultado.alcance()
                        + ". Empleados incluidos: " + resultado.cuantos() + ".",
                "",
                "Este archivo contiene datos personales y algunos sensibles —etnia, "
                        + "discapacidad y hábitos de vida y salud—, tratados bajo la Ley 1581 "
                        + "de 2012. Su finalidad declarada es el diseño del Programa de "
                        + "Vigilancia Laboral y del perfil anual del SG-SST (RF-EMP-09).",
                "",
                "Una vez descargado, el archivo queda fuera de los controles del sistema: "
                        + "Recuca no puede saber quién lo abre, ni retirarlo, ni borrarlo. "
                        + "Por eso la descarga queda registrada en la bitácora de auditoría con "
                        + "el usuario, la fecha y el alcance, y por eso ese alcance debe "
                        + "limitarse a lo estrictamente necesario para la finalidad anterior.",
                "",
                "No lo reenvíe ni lo almacene en carpetas compartidas sin control de acceso.");

        int n = 0;
        for (String linea : lineas) {
            Row fila = hoja.createRow(n++);
            Cell celda = fila.createCell(0);
            celda.setCellValue(linea);
            celda.setCellStyle(ajustado);
            if (!linea.isBlank() && linea.length() > 90) {
                fila.setHeightInPoints(14f * (1 + linea.length() / 90));
            }
        }
    }

    private static CellStyle estiloDeEncabezado(Workbook libro) {
        CellStyle estilo = libro.createCellStyle();
        Font negrita = libro.createFont();
        negrita.setBold(true);
        estilo.setFont(negrita);
        estilo.setFillForegroundColor(IndexedColors.GREY_25_PERCENT.getIndex());
        // El color va como «foreground» con patrón SOLID_FOREGROUND, que es como
        // POI expresa un relleno plano. Con setFillBackgroundColor el gris no se
        // ve: ese es el color del patrón, no el del relleno.
        estilo.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        estilo.setAlignment(HorizontalAlignment.LEFT);
        estilo.setBorderBottom(BorderStyle.THIN);
        return estilo;
    }

    private static void texto(Row fila, int columna, String valor) {
        if (valor != null) {
            fila.createCell(columna).setCellValue(valor);
        }
    }

    private static void numero(Row fila, int columna, Integer valor) {
        if (valor != null) {
            fila.createCell(columna).setCellValue(valor);
        }
    }

    private static void importe(Row fila, int columna, BigDecimal valor) {
        if (valor != null) {
            fila.createCell(columna).setCellValue(valor.doubleValue());
        }
    }
}
