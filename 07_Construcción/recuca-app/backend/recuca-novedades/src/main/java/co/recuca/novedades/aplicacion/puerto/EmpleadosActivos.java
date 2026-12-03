package co.recuca.novedades.aplicacion.puerto;

import co.recuca.compartido.dominio.EmpleadoId;

import java.util.List;

/**
 * CU-053 · el listado de empleados activos con su cargo, para el
 * consolidado general mensual y su filtro por cargo o área (FA-01, RF-EMP-11).
 * Puerto diminuto (DEC-066): M05 no depende de M02 para conocer el nombre y
 * el cargo, solo lo mínimo para mostrar una fila por empleado.
 */
public interface EmpleadosActivos {

    /** {@code cargoId}/{@code area} nulos = sin filtrar. */
    List<Resumen> listar(Long cargoId, String area);

    record Resumen(EmpleadoId id, String nombreCompleto, String cargo, String area) {}
}
