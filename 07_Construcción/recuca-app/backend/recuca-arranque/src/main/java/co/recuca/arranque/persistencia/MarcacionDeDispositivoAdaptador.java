package co.recuca.arranque.persistencia;

import co.recuca.asistencia.aplicacion.puerto.MarcacionDeDispositivoRepositorio;
import co.recuca.compartido.dominio.EmpleadoId;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Timestamp;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Optional;

/**
 * CU-057 · escritura de {@code asistencia.marcacion} de origen DISPOSITIVO
 * (distinto de {@code RegistroDeMarcacionManualAdaptador}, que solo toca
 * {@code MANUAL}, INV-MAR-02).
 */
@Repository
@Transactional
public class MarcacionDeDispositivoAdaptador implements MarcacionDeDispositivoRepositorio {

    private final JdbcTemplate jdbc;

    public MarcacionDeDispositivoAdaptador(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    @Transactional(readOnly = true)
    public boolean existeEvento(String idEventoExterno) {
        Boolean existe = jdbc.queryForObject("""
                SELECT EXISTS (SELECT 1 FROM asistencia.marcacion WHERE id_evento_externo = ?)
                """, Boolean.class, idEventoExterno);
        return Boolean.TRUE.equals(existe);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<String> ultimoTipoDelDia(EmpleadoId empleadoId, LocalDate fechaLocal) {
        return jdbc.query("""
                SELECT tipo FROM asistencia.marcacion
                 WHERE empleado_id = ? AND fecha_local = ? AND origen = 'DISPOSITIVO'
                 ORDER BY ocurrida_en DESC LIMIT 1
                """, (rs, i) -> rs.getString("tipo"), empleadoId.valor(), fechaLocal)
                .stream().findFirst();
    }

    @Override
    public long incorporar(EmpleadoId empleadoId, Instant ocurridaEn, LocalDate fechaLocal, String tipo,
                           String identificadorDispositivo, String idEventoExterno, boolean inconsistente,
                           long sincronizacionId) {
        return jdbc.queryForObject("""
                INSERT INTO asistencia.marcacion
                    (empleado_id, ocurrida_en, fecha_local, tipo, origen, identificador_dispositivo,
                     id_evento_externo, inconsistente, sincronizacion_id)
                VALUES (?, ?, ?, ?, 'DISPOSITIVO', ?, ?, ?, ?)
                RETURNING id
                """, Long.class, empleadoId.valor(), Timestamp.from(ocurridaEn), fechaLocal, tipo,
                identificadorDispositivo, idEventoExterno, inconsistente,
                sincronizacionId > 0 ? sincronizacionId : null);
    }
}
