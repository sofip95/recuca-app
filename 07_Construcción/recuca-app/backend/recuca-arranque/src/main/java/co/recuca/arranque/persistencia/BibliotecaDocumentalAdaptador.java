package co.recuca.arranque.persistencia;

import co.recuca.biblioteca.aplicacion.puerto.BibliotecaRepositorio;
import co.recuca.biblioteca.dominio.BibliotecaDocumental;
import co.recuca.biblioteca.dominio.BibliotecaId;
import co.recuca.biblioteca.dominio.CarpetaId;
import co.recuca.biblioteca.dominio.EstadoDeBiblioteca;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

/**
 * CU-107 · persistencia de {@code biblioteca.biblioteca_documental}.
 *
 * <p>JDBC directo, no JPA: {@code carpeta_raiz_id} se fija en una segunda
 * sentencia después de que {@link co.recuca.biblioteca.aplicacion.puerto.CarpetaRepositorio#crear}
 * calcule la ruta de la carpeta raíz con el identificador que esta misma
 * inserción produjo — una secuencia entre dos tablas que un
 * {@code @OneToOne} de Hibernate complicaría más de lo que simplifica.</p>
 */
@Repository
@Transactional
public class BibliotecaDocumentalAdaptador implements BibliotecaRepositorio {

    private final JdbcTemplate jdbc;

    public BibliotecaDocumentalAdaptador(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public BibliotecaDocumental guardar(BibliotecaDocumental biblioteca) {
        if (biblioteca.id().isPresent()) {
            long id = biblioteca.id().get().valor();
            jdbc.update("""
                    UPDATE biblioteca.biblioteca_documental SET nombre = ?, descripcion = ?, estado = ?
                     WHERE id = ?
                    """, biblioteca.nombre(), biblioteca.descripcion().orElse(null), biblioteca.estado().name(), id);
            return biblioteca;
        }

        Long id = jdbc.queryForObject("""
                INSERT INTO biblioteca.biblioteca_documental (nombre, descripcion, estado)
                VALUES (?, ?, ?)
                RETURNING id
                """, Long.class, biblioteca.nombre(), biblioteca.descripcion().orElse(null),
                biblioteca.estado().name());

        return BibliotecaDocumental.rehidratar(BibliotecaId.de(id), biblioteca.nombre(),
                biblioteca.descripcion().orElse(null), biblioteca.estado(), null);
    }

    @Override
    public void fijarCarpetaRaiz(BibliotecaId id, CarpetaId carpetaRaizId) {
        jdbc.update("UPDATE biblioteca.biblioteca_documental SET carpeta_raiz_id = ? WHERE id = ?",
                carpetaRaizId.valor(), id.valor());
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<BibliotecaDocumental> porId(BibliotecaId id) {
        return jdbc.query("SELECT * FROM biblioteca.biblioteca_documental WHERE id = ?",
                this::aDominio, id.valor()).stream().findFirst();
    }

    @Override
    @Transactional(readOnly = true)
    public List<BibliotecaDocumental> listar() {
        return jdbc.query("SELECT * FROM biblioteca.biblioteca_documental ORDER BY nombre", this::aDominio);
    }

    private BibliotecaDocumental aDominio(ResultSet rs, int fila) throws SQLException {
        long carpetaRaizId = rs.getLong("carpeta_raiz_id");
        boolean sinCarpetaRaiz = rs.wasNull();
        return BibliotecaDocumental.rehidratar(
                BibliotecaId.de(rs.getLong("id")),
                rs.getString("nombre"),
                rs.getString("descripcion"),
                EstadoDeBiblioteca.valueOf(rs.getString("estado")),
                sinCarpetaRaiz ? null : CarpetaId.de(carpetaRaizId));
    }
}
