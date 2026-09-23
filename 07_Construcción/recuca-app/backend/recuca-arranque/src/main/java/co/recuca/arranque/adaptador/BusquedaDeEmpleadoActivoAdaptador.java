package co.recuca.arranque.adaptador;

import co.recuca.empleados.aplicacion.puerto.EmpleadoRepositorio;
import co.recuca.empleados.dominio.EstadoDelEmpleado;
import co.recuca.novedades.aplicacion.puerto.BusquedaDeEmpleadoActivo;
import org.springframework.stereotype.Component;

import java.util.Optional;

/**
 * CU-042 · contra {@code EmpleadoRepositorio.porNumeroDeDocumento}, que ya
 * resuelve exactamente esta pregunta para CU-007 FE-01/FA-02 de M02.
 */
@Component
public class BusquedaDeEmpleadoActivoAdaptador implements BusquedaDeEmpleadoActivo {

    private final EmpleadoRepositorio empleados;

    public BusquedaDeEmpleadoActivoAdaptador(EmpleadoRepositorio empleados) {
        this.empleados = empleados;
    }

    @Override
    public Optional<Resultado> porCedula(String numeroDeDocumento) {
        return empleados.porNumeroDeDocumento(numeroDeDocumento)
                .map(f -> new Resultado(f.id(), f.nombreCompleto(), f.estado() != EstadoDelEmpleado.ACTIVO));
    }
}
