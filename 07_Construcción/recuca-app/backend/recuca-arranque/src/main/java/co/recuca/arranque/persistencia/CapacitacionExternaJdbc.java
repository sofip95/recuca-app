package co.recuca.arranque.persistencia;

import co.recuca.capacitaciones.aplicacion.puerto.CapacitacionExternaRepositorio;
import co.recuca.capacitaciones.dominio.CapacitacionExterna;
import co.recuca.capacitaciones.dominio.CapacitacionExterna.Participante;
import co.recuca.compartido.dominio.ArchivoAlmacenado;
import co.recuca.compartido.dominio.EmpleadoId;
import co.recuca.compartido.dominio.PeriodoLaboralId;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Date;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

/** M09 · {@code capacitaciones.capacitacion_externa} y sus participantes (CU-081). */
@Repository
@Transactional
public class CapacitacionExternaJdbc implements CapacitacionExternaRepositorio {

    private final JdbcTemplate jdbc;

    public CapacitacionExternaJdbc(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public CapacitacionExterna registrar(CapacitacionExterna c) {
        ArchivoAlmacenado g = c.certificadoGeneral();
        Long id = jdbc.queryForObject("""
                INSERT INTO capacitaciones.capacitacion_externa
                    (nombre, entidad_certificadora, fecha, archivo_ruta, archivo_nombre_original, archivo_formato,
                     archivo_tamano_bytes, archivo_hash)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?) RETURNING id
                """, Long.class, c.nombre(), c.entidadCertificadora(), Date.valueOf(c.fecha()),
                g == null ? null : g.ruta(), g == null ? null : g.nombreOriginal(), g == null ? null : g.formato(),
                g == null ? null : g.tamanoBytes(), g == null ? null : g.hash());
        for (Participante p : c.participantes()) {
            ArchivoAlmacenado a = p.certificado();
            jdbc.update("""
                    INSERT INTO capacitaciones.participante_capacitacion_externa
                        (capacitacion_externa_id, empleado_id, periodo_laboral_id, archivo_ruta, archivo_nombre_original,
                         archivo_formato, archivo_tamano_bytes, archivo_hash)
                    VALUES (?, ?, ?, ?, ?, ?, ?, ?)
                    """, id, p.empleadoId().valor(), p.periodoLaboralId().valor(), a == null ? null : a.ruta(),
                    a == null ? null : a.nombreOriginal(), a == null ? null : a.formato(),
                    a == null ? null : a.tamanoBytes(), a == null ? null : a.hash());
        }
        return porId(id).orElseThrow();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<CapacitacionExterna> porId(long id) {
        return jdbc.query("SELECT * FROM capacitaciones.capacitacion_externa WHERE id = ?", this::fila, id)
                .stream().findFirst();
    }

    @Override
    @Transactional(readOnly = true)
    public List<CapacitacionExterna> listar() {
        return jdbc.query("SELECT * FROM capacitaciones.capacitacion_externa ORDER BY fecha DESC, id DESC", this::fila);
    }

    @Override
    @Transactional(readOnly = true)
    public List<CapacitacionExterna> deEmpleado(EmpleadoId empleado) {
        return jdbc.query("""
                SELECT c.* FROM capacitaciones.capacitacion_externa c
                 WHERE EXISTS (SELECT 1 FROM capacitaciones.participante_capacitacion_externa p
                                WHERE p.capacitacion_externa_id = c.id AND p.empleado_id = ?)
                 ORDER BY c.fecha DESC, c.id DESC
                """, this::fila, empleado.valor());
    }

    private CapacitacionExterna fila(ResultSet rs, int i) throws SQLException {
        long id = rs.getLong("id");
        List<Participante> participantes = jdbc.query("""
                SELECT * FROM capacitaciones.participante_capacitacion_externa
                 WHERE capacitacion_externa_id = ? ORDER BY id
                """, (r, n) -> new Participante(r.getLong("id"), EmpleadoId.de(r.getLong("empleado_id")),
                PeriodoLaboralId.de(r.getLong("periodo_laboral_id")), archivo(r)), id);
        return new CapacitacionExterna(id, rs.getString("nombre"), rs.getString("entidad_certificadora"),
                rs.getDate("fecha").toLocalDate(), archivo(rs), participantes);
    }

    private static ArchivoAlmacenado archivo(ResultSet rs) throws SQLException {
        String ruta = rs.getString("archivo_ruta");
        if (ruta == null) return null;
        return new ArchivoAlmacenado(ruta, rs.getString("archivo_nombre_original"), rs.getString("archivo_formato"),
                rs.getLong("archivo_tamano_bytes"), rs.getString("archivo_hash").trim());
    }
}
