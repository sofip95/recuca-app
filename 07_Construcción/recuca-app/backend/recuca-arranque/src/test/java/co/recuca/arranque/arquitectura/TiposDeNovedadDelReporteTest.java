package co.recuca.arranque.arquitectura;

import co.recuca.novedades.dominio.EstadoDeNovedad;
import co.recuca.novedades.dominio.TipoDeNovedad;
import co.recuca.reportes.dominio.TiposDeNovedad;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * M13 no depende de M05 (DEC-204), así que repite los literales de tipo y
 * estado de novedad. Esta prueba vive en {@code recuca-arranque}, el único
 * módulo que ve a los dos, para que la copia no se desincronice en silencio:
 * un tipo nuevo en M05 que el reporte no conociera se rechazaría como filtro
 * y quedaría al final del desglose de CU-116.
 */
@DisplayName("M13 conoce los mismos tipos y estados de novedad que M05")
class TiposDeNovedadDelReporteTest {

    @Test
    @DisplayName("tipos, en el mismo orden, y la misma causa médica")
    void mismosTipos() {
        assertThat(TiposDeNovedad.TODOS)
                .containsExactlyElementsOf(Arrays.stream(TipoDeNovedad.values()).map(Enum::name).toList());
        assertThat(TiposDeNovedad.CAUSA_MEDICA)
                .isEqualTo(TipoDeNovedad.CAUSA_MEDICA.stream().map(Enum::name).collect(Collectors.toSet()));
    }

    @Test
    @DisplayName("estados")
    void mismosEstados() {
        assertThat(TiposDeNovedad.ESTADOS)
                .containsExactlyElementsOf(Arrays.stream(EstadoDeNovedad.values()).map(Enum::name).toList());
    }
}
