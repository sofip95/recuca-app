package co.recuca.capacitaciones.aplicacion.puerto;

import co.recuca.capacitaciones.dominio.CapacitacionExterna;
import co.recuca.compartido.dominio.EmpleadoId;

import java.util.List;
import java.util.Optional;

/** CU-081 · capacitaciones certificadas por terceros y sus participantes. */
public interface CapacitacionExternaRepositorio {

    CapacitacionExterna registrar(CapacitacionExterna nueva);

    Optional<CapacitacionExterna> porId(long id);

    /** De la más reciente a la más antigua. */
    List<CapacitacionExterna> listar();

    /** CU-081 criterio 4 · las del empleado, para su histórico. */
    List<CapacitacionExterna> deEmpleado(EmpleadoId empleado);
}
