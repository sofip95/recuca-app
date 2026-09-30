package co.recuca.asistencia.dominio;

import co.recuca.compartido.dominio.EmpleadoId;

import java.time.Instant;
import java.util.Objects;

/**
 * Correspondencia entre el identificador del dispositivo Hikvision y el
 * empleado (RF-ASI-03, CU-058). La cédula sigue siendo el identificador del
 * empleado; el del dispositivo es solo una referencia externa que apunta a
 * ella (RN-01, comentario de {@code asistencia.mapeo_identidad}).
 */
public record MapeoDeIdentidad(
        Long id,
        String identificadorDispositivo,
        EmpleadoId empleadoId,
        Instant asignadoEn,
        EstadoDeMapeo estado) {

    public MapeoDeIdentidad {
        Objects.requireNonNull(identificadorDispositivo, "El identificador del dispositivo es obligatorio");
        Objects.requireNonNull(empleadoId, "El empleado es obligatorio");
        Objects.requireNonNull(asignadoEn, "El instante de asignación es obligatorio");
        Objects.requireNonNull(estado, "El estado es obligatorio");
    }
}
