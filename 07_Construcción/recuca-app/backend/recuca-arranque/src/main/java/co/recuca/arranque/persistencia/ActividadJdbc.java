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
 * M09 · {@code capacitaciones.actividad} con su público ({@code actividad_cargo},
 * {@code actividad_area}) y sus destinatarios resueltos al programar
 * ({@code destinatario_actividad}). Sin DELETE: RN-19, criterio C6.
 */
@Repository
@Transactional
public class ActividadJdbc implements ActividadRepositorio {

    private final JdbcTemplate jdbc;
    private final NamedParameterJdbcTemplate nombrado;

    public ActividadJdbc(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
        this.nombrado = new NamedParameterJdbcTemplate(jdbc);
    }

    // ==================================================================
    // Actividades
    // ==================================================================

    @Override
    public Actividad crear(Actividad nueva, Set<EmpleadoId> destinatarios) {
        Long id = jdbc.queryForObject("""
                INSERT INTO capacitaciones.actividad
                    (nombre, descripcion, tipo_plan, anio, publico_tipo, estado, ventana_hora_inicio, ventana_hora_fin,
                     creada_en)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
                RETURNING id
                """, Long.class, nueva.nombre(), nueva.descripcion(), nueva.plan().name(), nueva.anio(),
                nueva.publico().tipo().name(), nueva.estado().name(), java.sql.Time.valueOf(nueva.ventana().inicio()),
                java.sql.Time.valueOf(nueva.ventana().fin()), Timestamp.from(nueva.creadaEn()));
        for (Long cargo : nueva.publico().cargoIds()) {
            jdbc.update("INSERT INTO capacitaciones.actividad_cargo (actividad_id, cargo_id) VALUES (?, ?)", id, cargo);
        }
        for (String area : nueva.publico().areas()) {
            jdbc.update("INSERT INTO capacitaciones.actividad_area (actividad_id, area) VALUES (?, ?)", id, area);
        }
        for (EmpleadoId e : destinatarios) {
            jdbc.update("INSERT INTO capacitaciones.destinatario_actividad (actividad_id, empleado_id) VALUES (?, ?)",
                    id, e.valor());
        }
        return nueva.conId(id);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Actividad> porId(long id) {
        return jdbc.query("SELECT * FROM capacitaciones.actividad WHERE id = ?", this::actividad, id)
                .stream().findFirst();
    }

    @Override
    @Transactional(readOnly = true)
    public List<Actividad> porIds(Collection<Long> ids) {
        if (ids.isEmpty()) return List.of();
        return nombrado.query("SELECT * FROM capacitaciones.actividad WHERE id IN (:ids)",
                Map.of("ids", List.copyOf(ids)), this::actividad);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Actividad> delPlan(TipoDePlan plan, int anio) {
        return jdbc.query("SELECT * FROM capacitaciones.actividad WHERE tipo_plan = ? AND anio = ? ORDER BY nombre",
                this::actividad, plan.name(), anio);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Actividad> noEjecutadas() {
        return jdbc.query("SELECT * FROM capacitaciones.actividad WHERE estado <> 'EJECUTADA' ORDER BY id",
                this::actividad);
    }

    @Override
    @Transactional(readOnly = true)
    public List<EmpleadoId> destinatarios(long actividadId) {
        return jdbc.queryForList(
                "SELECT empleado_id FROM capacitaciones.destinatario_actividad WHERE actividad_id = ?",
                Long.class, actividadId).stream().map(EmpleadoId::de).toList();
    }

    @Override
    public void actualizarEstado(long actividadId, EstadoDeActividad estado) {
        jdbc.update("UPDATE capacitaciones.actividad SET estado = ? WHERE id = ?", estado.name(), actividadId);
    }

    private Actividad actividad(ResultSet rs, int i) throws SQLException {
        long id = rs.getLong("id");
        TipoDePublico tipo = TipoDePublico.valueOf(rs.getString("publico_tipo"));
        Set<Long> cargos = new HashSet<>();
        Set<String> areas = new LinkedHashSet<>();
        Set<EmpleadoId> especificos = new HashSet<>();
        switch (tipo) {
            case POR_CARGO -> cargos.addAll(jdbc.queryForList(
                    "SELECT cargo_id FROM capacitaciones.actividad_cargo WHERE actividad_id = ?", Long.class, id));
            case POR_AREA -> areas.addAll(jdbc.queryForList(
                    "SELECT area FROM capacitaciones.actividad_area WHERE actividad_id = ? ORDER BY area",
                    String.class, id));
            case EMPLEADOS_ESPECIFICOS -> especificos.addAll(destinatarios(id));
            case TODOS -> { }
        }
        java.sql.Time inicio = rs.getTime("ventana_hora_inicio");
        java.sql.Time fin = rs.getTime("ventana_hora_fin");
        // Las filas de V8 anteriores a V28 no tenían ventana horaria; ninguna existe, pero se cubre.
        VentanaHoraria ventana = inicio == null ? new VentanaHoraria(java.time.LocalTime.of(0, 0),
                java.time.LocalTime.of(23, 59)) : new VentanaHoraria(inicio.toLocalTime(), fin.toLocalTime());
        return new Actividad(id, rs.getString("nombre"), rs.getString("descripcion"),
                TipoDePlan.valueOf(rs.getString("tipo_plan")), rs.getInt("anio"),
                new PublicoObjetivo(tipo, cargos, areas, especificos), ventana,
                EstadoDeActividad.valueOf(rs.getString("estado")), rs.getTimestamp("creada_en").toInstant());
    }
}
