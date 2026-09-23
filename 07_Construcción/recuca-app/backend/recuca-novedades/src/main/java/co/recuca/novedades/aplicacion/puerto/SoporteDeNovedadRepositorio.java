package co.recuca.novedades.aplicacion.puerto;

import co.recuca.novedades.dominio.NovedadId;
import co.recuca.novedades.dominio.SoporteDeNovedad;

import java.util.List;
import java.util.Optional;

/** Puerto de persistencia de {@link SoporteDeNovedad} ({@code novedades.soporte_novedad}). */
public interface SoporteDeNovedadRepositorio {

    SoporteDeNovedad guardar(SoporteDeNovedad soporte);

    /** El soporte vigente de la novedad, si tiene alguno (es opcional, CU-043 FA-01). */
    Optional<SoporteDeNovedad> vigenteDe(NovedadId novedadId);

    /** CU-043 FA-02 · todas las versiones, de la más reciente a la más antigua. */
    List<SoporteDeNovedad> historialDe(NovedadId novedadId);
}
