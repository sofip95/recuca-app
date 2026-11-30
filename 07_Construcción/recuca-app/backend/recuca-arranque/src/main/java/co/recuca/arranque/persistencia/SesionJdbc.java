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
/**
 * M09 · {@code capacitaciones.sesion_actividad} y los códigos QR invalidados
 * ({@code codigo_qr_anterior}, DEC-205). El año sale de la actividad.
 */
@Repository
@Transactional
public class SesionJdbc implements SesionRepositorio {

    private final JdbcTemplate jdbc;
    private final NamedParameterJdbcTemplate nombrado;

    public SesionJdbc(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
        this.nombrado = new NamedParameterJdbcTemplate(jdbc);
    }

    // ==================================================================
    // Sesiones
    // ==================================================================

    private static final String SELECT_SESION = """
            SELECT s.*, a.anio FROM capacitaciones.sesion_actividad s
              JOIN capacitaciones.actividad a ON a.id = s.actividad_id
            """;

    @Override
    public SesionDeActividad crear(SesionDeActividad nueva) {
        Long id = jdbc.queryForObject("""
                INSERT INTO capacitaciones.sesion_actividad (actividad_id, mes, estado, qr_vigente)
                VALUES (?, ?, ?, false) RETURNING id
                """, Long.class, nueva.actividadId(), nueva.mes(), nueva.estado().name());
        return new SesionDeActividad(id, nueva.actividadId(), nueva.anio(), nueva.mes(), null, null, null, false,
                nueva.estado(), null);
    }

    @Override
    public void actualizar(SesionDeActividad s) {
        jdbc.update("""
                UPDATE capacitaciones.sesion_actividad
                   SET fecha = ?, ventana_inicio = ?, ventana_fin = ?, codigo_qr = ?, qr_vigente = ?, estado = ?,
                       observaciones = ?
                 WHERE id = ?
                """, s.fecha() == null ? null : Date.valueOf(s.fecha()),
                s.ventana() == null ? null : Timestamp.from(s.ventana().inicio()),
                s.ventana() == null ? null : Timestamp.from(s.ventana().fin()),
                s.codigoQr(), s.qrVigente(), s.estado().name(), s.observaciones(), s.id());
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<SesionDeActividad> porId(long id) {
        return jdbc.query(SELECT_SESION + " WHERE s.id = ?", this::sesion, id).stream().findFirst();
    }

    @Override
    @Transactional(readOnly = true)
    public List<SesionDeActividad> deActividad(long actividadId) {
        return jdbc.query(SELECT_SESION + " WHERE s.actividad_id = ? ORDER BY s.mes", this::sesion, actividadId);
    }

    @Override
    @Transactional(readOnly = true)
    public List<SesionDeActividad> delPlan(TipoDePlan plan, int anio) {
        return jdbc.query(SELECT_SESION + " WHERE a.tipo_plan = ? AND a.anio = ? ORDER BY s.mes, s.id",
                this::sesion, plan.name(), anio);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<SesionDeActividad> porCodigoVigente(String codigo) {
        return jdbc.query(SELECT_SESION + " WHERE s.codigo_qr = ? AND s.qr_vigente", this::sesion, codigo)
                .stream().findFirst();
    }

    @Override
    @Transactional(readOnly = true)
    public boolean esCodigoInvalidado(String codigo) {
        return Boolean.TRUE.equals(jdbc.queryForObject(
                "SELECT EXISTS (SELECT 1 FROM capacitaciones.codigo_qr_anterior WHERE codigo = ?)",
                Boolean.class, codigo));
    }

    @Override
    public void registrarCodigoInvalidado(String codigo, long sesionId, Instant cuando, CuentaAccesoId quien) {
        jdbc.update("""
                INSERT INTO capacitaciones.codigo_qr_anterior (codigo, sesion_actividad_id, invalidado_en, invalidado_por)
                VALUES (?, ?, ?, ?)
                """, codigo, sesionId, Timestamp.from(cuando), quien == null ? null : quien.valor());
    }

    @Override
    @Transactional(readOnly = true)
    public List<SesionDeActividad> conFechaEntre(LocalDate desde, LocalDate hasta) {
        return jdbc.query(SELECT_SESION + " WHERE s.fecha BETWEEN ? AND ? AND s.estado <> 'CANCELADA' ORDER BY s.fecha",
                this::sesion, Date.valueOf(desde), Date.valueOf(hasta));
    }

    private SesionDeActividad sesion(ResultSet rs, int i) throws SQLException {
        Date fecha = rs.getDate("fecha");
        Timestamp inicio = rs.getTimestamp("ventana_inicio");
        Timestamp fin = rs.getTimestamp("ventana_fin");
        return new SesionDeActividad(rs.getLong("id"), rs.getLong("actividad_id"), rs.getInt("anio"), rs.getInt("mes"),
                fecha == null ? null : fecha.toLocalDate(),
                inicio == null || fin == null ? null : new VentanaDeValidez(inicio.toInstant(), fin.toInstant()),
                rs.getString("codigo_qr"), rs.getBoolean("qr_vigente"),
                EstadoDeSesion.valueOf(rs.getString("estado")), rs.getString("observaciones"));
    }
}
