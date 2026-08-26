package co.recuca.empleados.aplicacion.puerto;

import co.recuca.empleados.dominio.Cargo;
import co.recuca.empleados.dominio.CargoId;

import java.util.List;
import java.util.Optional;

/** Puerto de persistencia del catálogo de cargos (CU-131). */
public interface CargoRepositorio {

    Cargo guardar(Cargo cargo);

    Optional<Cargo> porId(CargoId id);

    /**
     * Todos los cargos, activos y desactivados, con el número de empleados que
     * tiene asignado cada uno (CU-131 paso 2).
     *
     * <p>El conteo se resuelve en la consulta y no cargando los empleados: la
     * pantalla necesita un número, no las fichas.</p>
     */
    List<ResumenDeCargo> listarConUso();

    /** Cargos seleccionables, para los formularios que asignan cargo (CU-007). */
    List<Cargo> activos();

    /**
     * Fila de la pantalla de administración. Es un objeto de lectura, no el
     * agregado: nadie debería poder modificar un cargo a partir de un listado.
     */
    record ResumenDeCargo(CargoId id, String nombre, String areaDependencia,
                          String estado, long empleadosAsignados) {}
}
