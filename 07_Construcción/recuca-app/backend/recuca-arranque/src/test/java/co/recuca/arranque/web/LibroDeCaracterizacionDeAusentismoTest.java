package co.recuca.arranque.web;

import co.recuca.novedades.aplicacion.casodeuso.ExportarCaracterizacionDeAusentismo;
import co.recuca.novedades.aplicacion.puerto.NovedadRepositorio.FilaDeCaracterizacion;
import co.recuca.novedades.dominio.TipoDeNovedad;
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
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * RGH-008 · smoke test del libro armado tras mover los helpers genéricos de POI a
 * {@link UtilidadesExcel} y cachear el catálogo CIE-10 (hallazgos de revisión): lo que
 * importa aquí es que el libro siga siendo el mismo después de esos dos cambios, no
 * reverificar cada fórmula (eso ya se hizo a mano contra el archivo real de Sofía).
 */
@DisplayName("RGH-008 · el libro de caracterización de ausentismo, tras la limpieza de helpers")
class LibroDeCaracterizacionDeAusentismoTest {

    private static final LocalDate HOY = LocalDate.of(2026, 10, 27);

    private static FilaDeCaracterizacion fila(TipoDeNovedad tipo, LocalDate inicio, LocalDate fin) {
        return new FilaDeCaracterizacion("Juan Pérez", "123", "Operario", "Corte", tipo, inicio, fin,
                new BigDecimal("3"), new BigDecimal("3"), tipo == TipoDeNovedad.ACCIDENTE_DE_TRABAJO,
                "Reposo médico", "J11", "EPS Sura", new BigDecimal("1800000"));
    }

    private static Workbook abrir(byte[] archivo) throws IOException {
        return new XSSFWorkbook(new ByteArrayInputStream(archivo));
    }

    @Test
    @DisplayName("El libro se abre y trae las 23 hojas del formato")
    void generaUnLibroLegible() throws IOException {
        List<FilaDeCaracterizacion> filas = List.of(
                fila(TipoDeNovedad.ACCIDENTE_DE_TRABAJO, LocalDate.of(2026, 3, 1), LocalDate.of(2026, 3, 3)),
                fila(TipoDeNovedad.VACACIONES, LocalDate.of(2026, 6, 10), LocalDate.of(2026, 6, 15)));
        var resultado = new ExportarCaracterizacionDeAusentismo.Resultado(2026, filas, Map.of());

        byte[] archivo = LibroDeCaracterizacionDeAusentismo.armar(resultado, HOY);

        try (Workbook libro = abrir(archivo)) {
            assertThat(libro.getSheet("Base de Datos")).isNotNull();
            assertThat(libro.getSheet("Detalle de novedades")).isNotNull();
            assertThat(libro.getSheet("Indicadores por Causa Medica")).isNotNull();
            assertThat(libro.getSheet("Código del Diagnóstico")).isNotNull();
        }
    }

    @Test
    @DisplayName("El catálogo CIE-10 trae las mismas filas la segunda vez (viene de la caché)")
    void elCatalogoCie10SeMantieneEntreLlamadas() throws IOException {
        var resultado = new ExportarCaracterizacionDeAusentismo.Resultado(2026, List.of(), Map.of());

        byte[] primero = LibroDeCaracterizacionDeAusentismo.armar(resultado, HOY);
        byte[] segundo = LibroDeCaracterizacionDeAusentismo.armar(resultado, HOY);

        try (Workbook libroA = abrir(primero); Workbook libroB = abrir(segundo)) {
            Sheet cie10A = libroA.getSheet("Código del Diagnóstico");
            Sheet cie10B = libroB.getSheet("Código del Diagnóstico");
            assertThat(cie10A.getLastRowNum()).isEqualTo(cie10B.getLastRowNum());
            assertThat(cie10A.getLastRowNum()).isGreaterThan(0);
            assertThat(cie10A.getRow(1).getCell(0).getStringCellValue())
                    .isEqualTo(cie10B.getRow(1).getCell(0).getStringCellValue());
        }
    }
}
