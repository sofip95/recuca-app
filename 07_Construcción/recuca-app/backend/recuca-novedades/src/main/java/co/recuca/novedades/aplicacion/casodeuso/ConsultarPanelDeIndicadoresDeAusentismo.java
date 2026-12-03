package co.recuca.novedades.aplicacion.casodeuso;

import co.recuca.compartido.dominio.Reloj;
import co.recuca.novedades.aplicacion.puerto.NovedadRepositorio;

import java.time.LocalDate;

/**
 * CU-047 · Consultar panel de indicadores de ausentismo.
 *
 * <p>Trazabilidad: RF-AUS-07 · RN-12 y RN-17 (los días perdidos son la suma
 * de los días digitados, no una derivación de calendario laboral).</p>
 *
 * <p>Insumo del indicador de ausentismo por causa médica del artículo 30 de
 * la Resolución 0312 de 2019: {@code causas} identifica por separado los
 * tipos de {@link co.recuca.novedades.dominio.TipoDeNovedad#CAUSA_MEDICA}.
 * </p>
 *
 * <p>Sin auditoría: es una consulta, nada se modifica (mismo criterio que
 * {@code ConsultarFichaDeEmpleado}).</p>
 */
public class ConsultarPanelDeIndicadoresDeAusentismo {

    private final NovedadRepositorio novedades;
    private final Reloj reloj;

    public ConsultarPanelDeIndicadoresDeAusentismo(NovedadRepositorio novedades, Reloj reloj) {
        this.novedades = novedades;
        this.reloj = reloj;
    }

    /** FA-01 · {@code cargoId}/{@code area} nulos = sin filtrar. FE-01 (periodo sin novedades) llega en ceros. */
    public NovedadRepositorio.ResumenDeIndicadores ejecutar(LocalDate desde, LocalDate hasta, Long cargoId,
                                                            String area) {
        return novedades.resumenDeIndicadores(desde, hasta, cargoId, area, reloj.hoy());
    }
}
