package co.recuca.novedades.aplicacion.casodeuso;

import co.recuca.novedades.aplicacion.puerto.BusquedaDeEmpleadoActivo;

import java.util.Optional;

/**
 * CU-042 · Buscar empleado por número de cédula (subproceso «include»,
 * RF-AUS-02).
 *
 * <p>Trazabilidad: RN-01 (la cédula identifica de forma única), RN-04 (por
 * defecto solo activos, aunque aquí se distingue explícitamente el
 * retirado de FE-02).</p>
 *
 * <p>Sin auditoría: es una búsqueda, no una acción crítica (mismo criterio
 * que {@code ConsultarFichaDeEmpleado}, DEC-073 «no se inventa»).</p>
 */
public class BuscarEmpleadoActivoPorCedula {

    private final BusquedaDeEmpleadoActivo busqueda;

    public BuscarEmpleadoActivoPorCedula(BusquedaDeEmpleadoActivo busqueda) {
        this.busqueda = busqueda;
    }

    public Optional<BusquedaDeEmpleadoActivo.Resultado> ejecutar(String numeroDeDocumento) {
        return busqueda.porCedula(numeroDeDocumento);
    }
}
