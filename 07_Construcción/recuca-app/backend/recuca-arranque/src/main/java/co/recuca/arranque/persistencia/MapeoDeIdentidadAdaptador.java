package co.recuca.arranque.persistencia;

import co.recuca.asistencia.aplicacion.puerto.MapeoDeIdentidadRepositorio;
import co.recuca.asistencia.dominio.EstadoDeMapeo;
import co.recuca.asistencia.dominio.MapeoDeIdentidad;
import co.recuca.compartido.dominio.EmpleadoId;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

/**
 * CU-058 · escritura y lectura de {@code asistencia.mapeo_identidad}.
 *
 * <p>{@link #asignar} hace en una sola operación lo que INV-MAP-01 e
 * INV-MAP-02 exigen: como máximo un mapeo {@code ACTIVO} por identificador,
 * y como máximo un mapeo {@code ACTIVO} por empleado (a pedido directo de
 * Sofía: un empleado tiene un solo dispositivo). Retirar ambos —el que tenía
 * el identificador, si era de otro empleado, y el que tenía el empleado, si
 * era otro dispositivo— dentro de la misma sentencia que el INSERT evita la
 * ventana entre un UPDATE y un INSERT separados donde dos asignaciones
 * concurrentes podrían dejar dos filas {@code ACTIVO} —justo lo que los
 * índices únicos parciales {@code uq_mapeo_identificador_activo} y {@code
 * uq_mapeo_empleado_activo} existen para impedir.</p>
 */
@Repository
@Transactional
public class MapeoDeIdentidadAdaptador implements MapeoDeIdentidadRepositorio {

    private final JdbcTemplate jdbc;

    public MapeoDeIdentidadAdaptador(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<MapeoDeIdentidad> buscarActivoPorIdentificador(String identificadorDispositivo) {
        return jdbc.query("""
                SELECT id, identificador_dispositivo, empleado_id, asignado_en, estado
                  FROM asistencia.mapeo_identidad
                 WHERE identificador_dispositivo = ? AND estado = 'ACTIVO'
                """, MapeoDeIdentidadAdaptador::mapear, identificadorDispositivo)
                .stream().findFirst();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<MapeoDeIdentidad> buscarActivoDeEmpleado(EmpleadoId empleadoId) {
        return jdbc.query("""
                SELECT id, identificador_dispositivo, empleado_id, asignado_en, estado
                  FROM asistencia.mapeo_identidad
                 WHERE empleado_id = ? AND estado = 'ACTIVO'
                """, MapeoDeIdentidadAdaptador::mapear, empleadoId.valor())
                .stream().findFirst();
    }

    @Override
    @Transactional(readOnly = true)
    public List<MapeoDeIdentidad> listarActivos() {
        return jdbc.query("""
                SELECT id, identificador_dispositivo, empleado_id, asignado_en, estado
                  FROM asistencia.mapeo_identidad
                 WHERE estado = 'ACTIVO'
                """, MapeoDeIdentidadAdaptador::mapear);
    }

    @Override
    public MapeoDeIdentidad asignar(String identificadorDispositivo, EmpleadoId empleadoId, Instant ahora) {
        jdbc.update("""
                UPDATE asistencia.mapeo_identidad SET estado = 'REASIGNADO'
                 WHERE estado = 'ACTIVO' AND (
                     (identificador_dispositivo = ? AND empleado_id <> ?)
                     OR (empleado_id = ? AND identificador_dispositivo <> ?)
                 )
                """, identificadorDispositivo, empleadoId.valor(), empleadoId.valor(), identificadorDispositivo);

        Long id = jdbc.queryForObject("""
                INSERT INTO asistencia.mapeo_identidad (identificador_dispositivo, empleado_id, asignado_en, estado)
                VALUES (?, ?, ?, 'ACTIVO')
                ON CONFLICT (identificador_dispositivo) WHERE estado = 'ACTIVO' DO NOTHING
                RETURNING id
                """, Long.class, identificadorDispositivo, empleadoId.valor(), Timestamp.from(ahora));

        if (id == null) {
            // Ya existía ACTIVO para este mismo empleado (asignar() repetido): se devuelve ese.
            return buscarActivoPorIdentificador(identificadorDispositivo).orElseThrow();
        }
        return new MapeoDeIdentidad(id, identificadorDispositivo, empleadoId, ahora, EstadoDeMapeo.ACTIVO);
    }

    private static MapeoDeIdentidad mapear(java.sql.ResultSet rs, int i) throws java.sql.SQLException {
        return new MapeoDeIdentidad(
                rs.getLong("id"),
                rs.getString("identificador_dispositivo"),
                EmpleadoId.de(rs.getLong("empleado_id")),
                rs.getTimestamp("asignado_en").toInstant(),
                EstadoDeMapeo.valueOf(rs.getString("estado")));
    }
}
