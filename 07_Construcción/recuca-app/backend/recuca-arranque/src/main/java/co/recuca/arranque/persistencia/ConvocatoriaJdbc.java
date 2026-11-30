package co.recuca.arranque.persistencia;

import co.recuca.capacitaciones.aplicacion.puerto.ActividadRepositorio;
import co.recuca.capacitaciones.aplicacion.puerto.ConvocatoriaRepositorio;
import co.recuca.capacitaciones.aplicacion.puerto.SesionRepositorio;
import co.recuca.capacitaciones.dominio.Actividad;
import co.recuca.capacitaciones.dominio.Convocatoria;
import co.recuca.capacitaciones.dominio.EstadoDeActividad;
import co.recuca.capacitaciones.dominio.EstadoDeSesion;
import co.recuca.capacitaciones.dominio.PublicoObjetivo;
import co.recuca.capacitaciones.dominio.ResultadoDeCorreo;
import co.recuca.capacitaciones.dominio.ResultadoDeNotificacion;
import co.recuca.capacitaciones.dominio.SesionDeActividad;
import co.recuca.capacitaciones.dominio.TipoDeConvocatoria;
import co.recuca.capacitaciones.dominio.TipoDePlan;
import co.recuca.capacitaciones.dominio.TipoDePublico;
import co.recuca.capacitaciones.dominio.VentanaDeValidez;
import co.recuca.capacitaciones.dominio.VentanaHoraria;
import co.recuca.compartido.dominio.CuentaAccesoId;
import co.recuca.compartido.dominio.EmpleadoId;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Date;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Collection;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * M09 · persistencia de {@code capacitaciones.actividad} (con su público y sus
 * destinatarios), {@code sesion_actividad}, {@code codigo_qr_anterior} y
 * {@code convocatoria_sesion} (DEC-205). Sin DELETE: RN-19, criterio C6.
 */
/** M09 · {@code capacitaciones.convocatoria_sesion}: cada envío por destinatario (CU-074, DEC-205). */
@Repository
@Transactional
public class ConvocatoriaJdbc implements ConvocatoriaRepositorio {

    private final JdbcTemplate jdbc;
    private final NamedParameterJdbcTemplate nombrado;

    public ConvocatoriaJdbc(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
        this.nombrado = new NamedParameterJdbcTemplate(jdbc);
    }

    // ==================================================================
    // Convocatorias
    // ==================================================================

    @Override
    public Convocatoria registrar(Convocatoria c) {
        String detalle = c.detalle() == null ? null : c.detalle().substring(0, Math.min(500, c.detalle().length()));
        Long id = jdbc.queryForObject("""
                INSERT INTO capacitaciones.convocatoria_sesion
                    (sesion_actividad_id, empleado_id, tipo, notificacion, correo, detalle, enviada_en, enviada_por)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?) RETURNING id
                """, Long.class, c.sesionId(), c.empleadoId().valor(), c.tipo().name(), c.notificacion().name(),
                c.correo().name(), detalle, Timestamp.from(c.enviadaEn()),
                c.enviadaPor() == null ? null : c.enviadaPor().valor());
        return new Convocatoria(id, c.sesionId(), c.empleadoId(), c.tipo(), c.notificacion(), c.correo(), detalle,
                c.enviadaEn(), c.enviadaPor());
    }

    @Override
    @Transactional(readOnly = true)
    public List<Convocatoria> deSesion(long sesionId) {
        return jdbc.query("""
                SELECT * FROM capacitaciones.convocatoria_sesion WHERE sesion_actividad_id = ?
                 ORDER BY enviada_en DESC, id DESC
                """, this::convocatoria, sesionId);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Convocatoria> deEmpleado(EmpleadoId empleado) {
        return jdbc.query("""
                SELECT * FROM capacitaciones.convocatoria_sesion WHERE empleado_id = ? ORDER BY enviada_en DESC, id DESC
                """, this::convocatoria, empleado.valor());
    }

    @Override
    @Transactional(readOnly = true)
    public Set<EmpleadoId> convocados(long sesionId) {
        return new LinkedHashSet<>(jdbc.queryForList("""
                SELECT DISTINCT empleado_id FROM capacitaciones.convocatoria_sesion
                 WHERE sesion_actividad_id = ? AND tipo = 'CONVOCATORIA'
                """, Long.class, sesionId).stream().map(EmpleadoId::de).toList());
    }

    @Override
    @Transactional(readOnly = true)
    public boolean hayDeTipo(long sesionId, TipoDeConvocatoria tipo) {
        return Boolean.TRUE.equals(jdbc.queryForObject("""
                SELECT EXISTS (SELECT 1 FROM capacitaciones.convocatoria_sesion
                                WHERE sesion_actividad_id = ? AND tipo = ?)
                """, Boolean.class, sesionId, tipo.name()));
    }

    private Convocatoria convocatoria(ResultSet rs, int i) throws SQLException {
        long por = rs.getLong("enviada_por");
        boolean sinPor = rs.wasNull();
        return new Convocatoria(rs.getLong("id"), rs.getLong("sesion_actividad_id"),
                EmpleadoId.de(rs.getLong("empleado_id")), TipoDeConvocatoria.valueOf(rs.getString("tipo")),
                ResultadoDeNotificacion.valueOf(rs.getString("notificacion")),
                ResultadoDeCorreo.valueOf(rs.getString("correo")), rs.getString("detalle"),
                rs.getTimestamp("enviada_en").toInstant(), sinPor ? null : CuentaAccesoId.de(por));
    }
}
