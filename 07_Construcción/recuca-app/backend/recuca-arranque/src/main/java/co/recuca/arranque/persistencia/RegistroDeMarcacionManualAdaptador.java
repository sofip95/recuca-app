package co.recuca.arranque.persistencia;

import co.recuca.compartido.dominio.CuentaAccesoId;
import co.recuca.compartido.dominio.EmpleadoId;
import co.recuca.compartido.dominio.Reloj;
import co.recuca.novedades.aplicacion.puerto.RegistroDeMarcacionManual;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Timestamp;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZonedDateTime;

/**
 * CU-054 · escritura de {@code asistencia.marcacion} de origen manual (M07,
 * puerto diminuto, DEC-166).
 *
 * <p>{@code recuca_app} recibió {@code DELETE} sobre esta tabla en V15,
 * scoped por {@code AND origen = 'MANUAL'} en cada sentencia de esta clase
 * — nunca en las de {@code DISPOSITIVO} (RN-18). Ver el comentario de V15
 * para el modelo de confianza completo.</p>
 */
@Repository
@Transactional
public class RegistroDeMarcacionManualAdaptador implements RegistroDeMarcacionManual {

    private final JdbcTemplate jdbc;
    private final Reloj reloj;

    public RegistroDeMarcacionManualAdaptador(JdbcTemplate jdbc, Reloj reloj) {
        this.jdbc = jdbc;
        this.reloj = reloj;
    }

    @Override
    @Transactional(readOnly = true)
    public boolean existeMarcacionDeDispositivo(EmpleadoId empleadoId, LocalDate fecha) {
        Boolean existe = jdbc.queryForObject("""
                SELECT EXISTS (SELECT 1 FROM asistencia.marcacion
                 WHERE empleado_id = ? AND fecha_local = ? AND origen = 'DISPOSITIVO')
                """, Boolean.class, empleadoId.valor(), fecha);
        return Boolean.TRUE.equals(existe);
    }

    @Override
    public void reemplazarManualesDelDia(EmpleadoId empleadoId, LocalDate fecha, LocalTime horaEntrada,
                                         LocalTime horaSalida, CuentaAccesoId registradaPor) {
        jdbc.update("DELETE FROM asistencia.marcacion WHERE empleado_id = ? AND fecha_local = ? AND origen = 'MANUAL'",
                empleadoId.valor(), fecha);

        insertar(empleadoId, fecha, horaEntrada, "ENTRADA", registradaPor);
        insertar(empleadoId, fecha, horaSalida, "SALIDA", registradaPor);
    }

    private void insertar(EmpleadoId empleadoId, LocalDate fecha, LocalTime hora, String tipo,
                          CuentaAccesoId registradaPor) {
        Instant ocurridaEn = ZonedDateTime.of(fecha, hora, reloj.zona()).toInstant();
        jdbc.update("""
                INSERT INTO asistencia.marcacion
                    (empleado_id, ocurrida_en, fecha_local, tipo, origen, registrada_por)
                VALUES (?, ?, ?, ?, 'MANUAL', ?)
                """, empleadoId.valor(), Timestamp.from(ocurridaEn), fecha, tipo, registradaPor.valor());
    }
}
