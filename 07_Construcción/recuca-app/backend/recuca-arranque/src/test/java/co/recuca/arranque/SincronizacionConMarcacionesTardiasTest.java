package co.recuca.arranque;

import co.recuca.asistencia.aplicacion.casodeuso.SincronizarMarcacionesDesdeHikvision;
import co.recuca.asistencia.aplicacion.puerto.EventoAccesoNoResueltoRepositorio;
import co.recuca.asistencia.aplicacion.puerto.EventosDeAccesoHikvision;
import co.recuca.asistencia.aplicacion.puerto.EventosDeAccesoHikvision.ApiNoDisponible;
import co.recuca.asistencia.aplicacion.puerto.EventosDeAccesoHikvision.EventoBruto;
import co.recuca.asistencia.aplicacion.puerto.EventosDeAccesoHikvision.Pagina;
import co.recuca.asistencia.aplicacion.puerto.MapeoDeIdentidadRepositorio;
import co.recuca.asistencia.aplicacion.puerto.MarcacionDeDispositivoRepositorio;
import co.recuca.asistencia.aplicacion.puerto.NotificadorDeAsistencia;
import co.recuca.asistencia.aplicacion.puerto.SincronizacionRepositorio;
import co.recuca.compartido.dominio.Reloj;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * DEC-214 · un terminal que estuvo sin internet entrega tarde sus marcaciones,
 * con la hora en que ocurrieron: cada corrida vuelve a mirar los tres días
 * anteriores a la última.
 */
@DisplayName("CU-057 · marcaciones que llegan tarde")
class SincronizacionConMarcacionesTardiasTest {

    private static final Instant MARCA = Instant.parse("2026-12-17T15:00:00Z");
    private static final Instant AHORA = MARCA.plus(Duration.ofHours(1));

    private final EventosDeAccesoHikvision eventos = mock(EventosDeAccesoHikvision.class);
    private final MapeoDeIdentidadRepositorio mapeos = mock(MapeoDeIdentidadRepositorio.class);
    private final MarcacionDeDispositivoRepositorio marcaciones = mock(MarcacionDeDispositivoRepositorio.class);
    private final EventoAccesoNoResueltoRepositorio noResueltos = mock(EventoAccesoNoResueltoRepositorio.class);
    private final SincronizacionRepositorio corridas = mock(SincronizacionRepositorio.class);
    private final Reloj reloj = mock(Reloj.class);
    private final SincronizarMarcacionesDesdeHikvision sincronizar = new SincronizarMarcacionesDesdeHikvision(
            eventos, mapeos, marcaciones, noResueltos, corridas, mock(NotificadorDeAsistencia.class), reloj);

    @BeforeEach
    void preparar() {
        when(reloj.ahora()).thenReturn(AHORA);
        when(corridas.marcaUltimaExitosa()).thenReturn(Optional.of(MARCA));
        when(corridas.iniciar(false)).thenReturn(1L);
        when(mapeos.buscarActivoPorIdentificador(anyString())).thenReturn(Optional.empty());
    }

    private static EventoBruto evento(String id, Instant ocurrido) {
        return new EventoBruto(id, "huella-1", ocurrido, null, "{}");
    }

    @Test
    @DisplayName("consulta desde tres días antes, toma la tardía y descarta la ya registrada")
    void tomaLaTardia() {
        Instant ayer = MARCA.minus(Duration.ofDays(1));
        when(marcaciones.existeEvento("conocida")).thenReturn(true);
        when(eventos.buscar(any(), any(), anyInt(), anyInt())).thenReturn(
                new Pagina(List.of(evento("conocida", ayer), evento("tardia", ayer.plusSeconds(60))), 2));

        var r = sincronizar.ejecutar(null, null, false);

        verify(eventos).buscar(eq(MARCA.minus(Duration.ofDays(3))), eq(AHORA), eq(1), anyInt());
        assertThat(r.descartados()).isEqualTo(1);
        verify(noResueltos).conservar(anyString(), eq(ayer.plusSeconds(60)), eq("tardia"), anyString());
        verify(noResueltos, never()).conservar(anyString(), any(), eq("conocida"), anyString());
    }

    @Test
    @DisplayName("si falla a mitad del solape, la marca guardada no retrocede")
    void laMarcaNoRetrocede() {
        when(eventos.buscar(any(), any(), eq(1), anyInt())).thenReturn(
                new Pagina(List.of(evento("vieja", MARCA.minus(Duration.ofDays(2)))), 500));
        when(eventos.buscar(any(), any(), eq(2), anyInt())).thenThrow(new ApiNoDisponible("caída", null));

        assertThat(sincronizar.ejecutar(null, null, false).resultado()).isEqualTo("FALLIDA");
        verify(corridas).finalizar(anyLong(), eq("FALLIDA"), anyInt(), anyInt(), anyInt(), anyInt(), anyString(),
                eq(MARCA));
    }
}
