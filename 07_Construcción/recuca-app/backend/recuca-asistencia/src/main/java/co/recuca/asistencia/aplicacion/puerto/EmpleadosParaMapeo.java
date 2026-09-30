package co.recuca.asistencia.aplicacion.puerto;

import co.recuca.compartido.dominio.EmpleadoId;

import java.util.List;
import java.util.Optional;

/**
 * Puerto diminuto hacia M02 (DEC-066): M07 no depende de {@code
 * recuca-empleados} para conocer lo mínimo que CU-058 necesita mostrar y
 * validar — nombre, cédula y si el empleado está retirado (FE-02).
 */
public interface EmpleadosParaMapeo {

    /** CU-058 paso 2 · empleados activos, para el panel de configuración del mapeo. */
    List<Resumen> listarActivos();

    /** CU-058 paso 5/FE-02 · el empleado al que se le quiere asignar un identificador. */
    Optional<Resumen> consultar(EmpleadoId empleadoId);

    record Resumen(EmpleadoId id, String cedula, String nombreCompleto, boolean retirado) {}
}
