package co.recuca.asistencia.aplicacion.puerto;

import co.recuca.asistencia.dominio.MapeoDeIdentidad;
import co.recuca.compartido.dominio.EmpleadoId;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

/** Persistencia de {@code asistencia.mapeo_identidad} (CU-058). */
public interface MapeoDeIdentidadRepositorio {

    /**
     * El mapeo {@code ACTIVO} de ese identificador, si existe. Es la
     * comprobación de CU-058 FE-01 (paso 5) y también resuelve la identidad
     * de un evento entrante en CU-057.
     */
    Optional<MapeoDeIdentidad> buscarActivoPorIdentificador(String identificadorDispositivo);

    /** El mapeo {@code ACTIVO} de ese empleado, si tiene uno (CU-058 paso 2). */
    Optional<MapeoDeIdentidad> buscarActivoDeEmpleado(EmpleadoId empleadoId);

    /** Todos los mapeos {@code ACTIVO}, para el panel de configuración (CU-058 paso 2). */
    List<MapeoDeIdentidad> listarActivos();

    /**
     * Asigna el identificador a ese empleado (CU-058 pasos 6 y FA-02): si ya
     * existía un mapeo {@code ACTIVO} para ese identificador —de otro
     * empleado—, esta operación lo deja {@code REASIGNADO} sin tocar las
     * marcaciones ya incorporadas (RN-01, INV-MAP-01) e inserta el nuevo
     * mapeo {@code ACTIVO}. Debe ejecutarse dentro de la transacción del
     * caso de uso.
     */
    MapeoDeIdentidad asignar(String identificadorDispositivo, EmpleadoId empleadoId, Instant ahora);
}
