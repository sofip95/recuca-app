package co.recuca.contratos.aplicacion.puerto;

import co.recuca.compartido.dominio.EmpleadoId;

import java.util.Map;

/**
 * Los datos de la ficha que una plantilla puede usar (origen {@code EMPLEADO}
 * de {@link co.recuca.contratos.dominio.CampoDePlantilla}), ya escritos como
 * deben aparecer en el contrato: fechas en letras, salario en pesos, tipo de
 * documento con su nombre. Puerto hacia M02 (DEC-066), mismo criterio que
 * {@link CargoDelCatalogo}.
 *
 * <p>Un campo vacío en la ficha no aparece en el mapa: CU-034 FE-02 lo
 * señala en vez de generar un contrato con un hueco.</p>
 */
public interface DatosDelEmpleadoParaPlantilla {

    Map<String, String> valoresDe(EmpleadoId empleadoId);
}
