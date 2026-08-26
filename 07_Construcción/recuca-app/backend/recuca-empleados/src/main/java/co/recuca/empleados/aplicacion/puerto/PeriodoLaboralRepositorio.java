package co.recuca.empleados.aplicacion.puerto;

import co.recuca.compartido.dominio.EmpleadoId;
import co.recuca.empleados.dominio.PeriodoLaboral;

import java.util.List;
import java.util.Optional;

/**
 * Puerto de persistencia del vínculo laboral (DEC-023, DEC-076).
 *
 * <p>Es un puerto propio y no métodos dentro de {@link EmpleadoRepositorio}
 * porque el periodo tiene ciclo de vida propio: lo abre CU-007, lo cierra CU-017
 * y CU-127 abre el siguiente. Mezclarlos habría hecho que guardar una ficha
 * pudiera, sin quererlo, tocar el vínculo.</p>
 */
public interface PeriodoLaboralRepositorio {

    /**
     * Guarda el periodo, asociándolo al empleado indicado.
     *
     * <p>El identificador del empleado se pasa aparte porque en CU-007 el periodo
     * se construye antes de que la ficha exista en la base y por tanto antes de
     * que ese identificador exista.</p>
     */
    PeriodoLaboral guardar(PeriodoLaboral periodo, EmpleadoId empleadoId);

    /** El periodo vigente, si lo hay. A lo sumo uno ({@code uq_periodo_uno_vigente}). */
    Optional<PeriodoLaboral> vigenteDe(EmpleadoId empleadoId);

    /** Todos los periodos del empleado, del más antiguo al más reciente (CU-018). */
    List<PeriodoLaboral> de(EmpleadoId empleadoId);
}
