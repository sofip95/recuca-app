package co.recuca.arranque.web;

import co.recuca.empleados.aplicacion.casodeuso.DescargarPerfilSociodemografico;
import co.recuca.empleados.aplicacion.puerto.PerfilSociodemografico;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * CU-019 · el archivo que se descarga.
 *
 * <p>Sin base de datos ni Spring: lo que se comprueba aquí es la conversión de
 * filas a libro de cálculo, que es lo único que este código hace. El archivo se
 * vuelve a abrir con POI en lugar de mirar los bytes, porque lo que interesa no
 * es que se haya escrito algo sino que <b>Excel pueda leerlo</b>.</p>
 */
@DisplayName("CU-019 · el libro del perfil sociodemográfico")
class LibroDePerfilSociodemograficoTest {

    private static final LocalDate HOY = LocalDate.of(2026, 8, 26);

    private static PerfilSociodemografico.Fila fila(String cedula, String nombres, String habitos) {
        return new PerfilSociodemografico.Fila(
                "CC", cedula, nombres, "Mora", 35,
                "Femenino", "Ninguna", "Ninguna", "Soltera", "Envigado",
                "Propia", "Bus", "Profesional", null,
                2, true, "Ingeniera", new BigDecimal("350000"),
                habitos, "45 minutos en bus", "Leer",
                "Analista de perfiles", "Administración", "ACTIVO");
    }

    private static Workbook abrir(byte[] archivo) throws IOException {
        return new XSSFWorkbook(new ByteArrayInputStream(archivo));
    }

    private static DescargarPerfilSociodemografico.Resultado resultado(
            List<PerfilSociodemografico.Fila> filas, String alcance) {
        return new DescargarPerfilSociodemografico.Resultado(filas, alcance, filas.size());
    }

    @Test
    @DisplayName("El archivo se abre, tiene las dos hojas y una fila por empleado")
    void generaUnLibroLegible() throws IOException {
        byte[] archivo = LibroDePerfilSociodemografico.armar(
                resultado(List.of(fila("111", "Hilda", "Fuma ocasionalmente"),
                                  fila("222", "Omar", null)),
                        "los empleados activos"),
                HOY);

        try (Workbook libro = abrir(archivo)) {
            assertThat(libro.getNumberOfSheets()).isEqualTo(2);
            Sheet datos = libro.getSheet("Perfil sociodemográfico");
            assertThat(datos).isNotNull();

            // Encabezado más dos empleados.
            assertThat(datos.getLastRowNum()).isEqualTo(2);
            assertThat(datos.getRow(0).getCell(0).getStringCellValue())
                    .isEqualTo("Tipo de documento");
            assertThat(datos.getRow(1).getCell(1).getStringCellValue()).isEqualTo("111");
            assertThat(datos.getRow(2).getCell(1).getStringCellValue()).isEqualTo("222");
        }
    }

    @Test
    @DisplayName("Las 24 columnas del Anexo D están, y en el orden declarado")
    void llevaTodasLasColumnas() throws IOException {
        byte[] archivo = LibroDePerfilSociodemografico.armar(
                resultado(List.of(fila("111", "Hilda", "Fuma")), "los empleados activos"), HOY);

        try (Workbook libro = abrir(archivo)) {
            Sheet datos = libro.getSheet("Perfil sociodemográfico");
            List<String> encabezados = IntStream.range(0, 24)
                    .mapToObj(i -> datos.getRow(0).getCell(i).getStringCellValue())
                    .toList();

            assertThat(encabezados)
                    .startsWith("Tipo de documento", "Número de documento", "Nombres", "Apellidos", "Edad")
                    .contains("Etnia", "Discapacidad", "Hábitos de vida y salud")
                    .endsWith("Cargo", "Área o dependencia", "Estado del vínculo");
        }
    }

    @Test
    @DisplayName("Un campo vacío deja la celda vacía, no la palabra «null»")
    void losNulosNoSeEscriben() throws IOException {
        byte[] archivo = LibroDePerfilSociodemografico.armar(
                resultado(List.of(fila("222", "Omar", null)), "los empleados activos"), HOY);

        try (Workbook libro = abrir(archivo)) {
            Sheet datos = libro.getSheet("Perfil sociodemográfico");
            // Hábitos de vida y salud es la columna 18 (base cero) y llega nula.
            assertThat(datos.getRow(1).getCell(18)).isNull();
            // Y el nivel de Sisbén, la 13, también.
            assertThat(datos.getRow(1).getCell(13)).isNull();
        }
    }

    @Test
    @DisplayName("La advertencia de protección de datos viaja dentro del archivo")
    void elAvisoLegalVaEnElArchivo() throws IOException {
        byte[] archivo = LibroDePerfilSociodemografico.armar(
                resultado(List.of(fila("111", "Hilda", "Fuma")),
                        "todos los empleados, incluidos los retirados"),
                HOY);

        try (Workbook libro = abrir(archivo)) {
            Sheet aviso = libro.getSheet("Aviso de protección de datos");
            assertThat(aviso).isNotNull();

            StringBuilder texto = new StringBuilder();
            aviso.forEach(fila -> fila.forEach(celda -> texto.append(celda.getStringCellValue())));

            // Las tres cosas que el archivo tiene que poder decir por sí mismo
            // cuando ya lleve meses circulando por correo.
            assertThat(texto.toString())
                    .contains("Ley 1581")
                    .contains("2026-08-26")
                    .contains("todos los empleados, incluidos los retirados");
        }
    }
}
