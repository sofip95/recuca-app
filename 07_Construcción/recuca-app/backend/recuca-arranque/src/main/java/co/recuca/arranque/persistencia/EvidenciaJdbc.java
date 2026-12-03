package co.recuca.arranque.persistencia;

import co.recuca.capacitaciones.aplicacion.puerto.EvidenciaRepositorio;
import co.recuca.capacitaciones.dominio.EstadoDeEvidencia;
import co.recuca.capacitaciones.dominio.Evidencia;
import co.recuca.compartido.dominio.ArchivoAlmacenado;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.List;
import java.util.Optional;

/** M09 · {@code capacitaciones.evidencia_sesion} (CU-080). Retirar cambia el estado; nada se borra (RN-19). */
@Repository
@Transactional
public class EvidenciaJdbc implements EvidenciaRepositorio {

    private final JdbcTemplate jdbc;

    public EvidenciaJdbc(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public Evidencia agregar(Evidencia e) {
        Long id = jdbc.queryForObject("""
                INSERT INTO capacitaciones.evidencia_sesion
                    (sesion_actividad_id, archivo_ruta, archivo_nombre_original, archivo_formato, archivo_tamano_bytes,
                     archivo_hash, descripcion, estado, cargada_en)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?) RETURNING id
                """, Long.class, e.sesionId(), e.archivo().ruta(), e.archivo().nombreOriginal(), e.archivo().formato(),
                e.archivo().tamanoBytes(), e.archivo().hash(), e.descripcion(), e.estado().name(),
                Timestamp.from(e.cargadaEn()));
        return new Evidencia(id, e.sesionId(), e.archivo(), e.descripcion(), e.estado(), e.cargadaEn());
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Evidencia> porId(long id) {
        return jdbc.query("SELECT * FROM capacitaciones.evidencia_sesion WHERE id = ?", this::fila, id)
                .stream().findFirst();
    }

    @Override
    @Transactional(readOnly = true)
    public List<Evidencia> deSesion(long sesionId, boolean incluirRetiradas) {
        return jdbc.query("SELECT * FROM capacitaciones.evidencia_sesion WHERE sesion_actividad_id = ?"
                        + (incluirRetiradas ? "" : " AND estado = 'VISIBLE'") + " ORDER BY cargada_en",
                this::fila, sesionId);
    }

    @Override
    public void retirarDeLaVista(long id) {
        jdbc.update("UPDATE capacitaciones.evidencia_sesion SET estado = 'RETIRADO_DE_VISTA' WHERE id = ?", id);
    }

    private Evidencia fila(ResultSet rs, int i) throws SQLException {
        return new Evidencia(rs.getLong("id"), rs.getLong("sesion_actividad_id"),
                new ArchivoAlmacenado(rs.getString("archivo_ruta"), rs.getString("archivo_nombre_original"),
                        rs.getString("archivo_formato"), rs.getLong("archivo_tamano_bytes"),
                        rs.getString("archivo_hash").trim()),
                rs.getString("descripcion"), EstadoDeEvidencia.valueOf(rs.getString("estado")),
                rs.getTimestamp("cargada_en").toInstant());
    }
}
