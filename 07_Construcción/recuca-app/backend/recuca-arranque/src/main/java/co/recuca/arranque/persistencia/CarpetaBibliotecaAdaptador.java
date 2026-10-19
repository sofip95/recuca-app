package co.recuca.arranque.persistencia;

import co.recuca.biblioteca.aplicacion.puerto.CarpetaRepositorio;
import co.recuca.biblioteca.dominio.BibliotecaId;
import co.recuca.biblioteca.dominio.CarpetaBiblioteca;
import co.recuca.biblioteca.dominio.CarpetaId;
import co.recuca.biblioteca.dominio.EstadoDeVisibilidad;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

/**
 * CU-108 · persistencia de {@code biblioteca.carpeta_biblioteca}.
 *
 * <h2>La ruta materializada se calcula en dos pasos al crear</h2>
 *
 * <p>{@code ruta} es {@code NOT NULL} y depende del identificador autogenerado
 * de la propia fila, que no existe antes de insertar. {@link #crear} inserta
 * con un valor provisional que ya cumple {@code ck_carpeta_ruta} ({@code '/'}),
 * recupera el identificador, calcula la ruta real a partir de la del padre (o
 * {@code "/" + id + "/"} si es la raíz) y la corrige con una segunda
 * sentencia, dentro de la misma transacción que abre el caso de uso.</p>
 *
 * <h2>Mover recalcula la ruta de toda la descendencia</h2>
 *
 * <p>{@link #mover} reemplaza el prefijo de la ruta antigua por el nuevo en
 * una sola sentencia que alcanza a la carpeta movida y a todos sus
 * descendientes a la vez ({@code ruta LIKE rutaAntigua || '%'}): mover un
 * subárbol nunca dejó sin actualizar la ruta de una subcarpeta, porque las
 * actualiza todas en el mismo {@code UPDATE}.</p>
 */
@Repository
@Transactional
public class CarpetaBibliotecaAdaptador implements CarpetaRepositorio {

    private final JdbcTemplate jdbc;

    public CarpetaBibliotecaAdaptador(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public CarpetaBiblioteca crear(CarpetaBiblioteca nueva) {
        Long id = jdbc.queryForObject("""
                INSERT INTO biblioteca.carpeta_biblioteca
                    (biblioteca_documental_id, carpeta_padre_id, nombre, ruta, estado)
                VALUES (?, ?, ?, '/', ?)
                RETURNING id
                """, Long.class, nueva.bibliotecaId().valor(),
                nueva.carpetaPadreId().map(CarpetaId::valor).orElse(null), nueva.nombre(),
                nueva.estado().name());

        String rutaPadre = nueva.carpetaPadreId()
                .map(padreId -> jdbc.queryForObject(
                        "SELECT ruta FROM biblioteca.carpeta_biblioteca WHERE id = ?", String.class, padreId.valor()))
                .orElse("/");
        String rutaNueva = rutaPadre + id + "/";
        jdbc.update("UPDATE biblioteca.carpeta_biblioteca SET ruta = ? WHERE id = ?", rutaNueva, id);

        return CarpetaBiblioteca.rehidratar(CarpetaId.de(id), nueva.bibliotecaId(), nueva.carpetaPadreId().orElse(null),
                nueva.nombre(), nueva.estado());
    }

    @Override
    public CarpetaBiblioteca guardar(CarpetaBiblioteca carpeta) {
        jdbc.update("UPDATE biblioteca.carpeta_biblioteca SET nombre = ?, estado = ? WHERE id = ?",
                carpeta.nombre(), carpeta.estado().name(), carpeta.id().orElseThrow().valor());
        return carpeta;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<CarpetaBiblioteca> porId(CarpetaId id) {
        return jdbc.query("SELECT * FROM biblioteca.carpeta_biblioteca WHERE id = ?",
                this::aDominio, id.valor()).stream().findFirst();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<CarpetaBiblioteca> raizDe(BibliotecaId bibliotecaId) {
        return jdbc.query("""
                SELECT * FROM biblioteca.carpeta_biblioteca
                 WHERE biblioteca_documental_id = ? AND carpeta_padre_id IS NULL
                """, this::aDominio, bibliotecaId.valor()).stream().findFirst();
    }

    @Override
    @Transactional(readOnly = true)
    public List<CarpetaBiblioteca> hijasDe(CarpetaId carpetaPadreId, boolean incluirRetiradas) {
        String filtroEstado = incluirRetiradas ? "" : " AND estado = 'VISIBLE'";
        return jdbc.query("""
                SELECT * FROM biblioteca.carpeta_biblioteca
                 WHERE carpeta_padre_id = ?""" + filtroEstado + """

                 ORDER BY nombre
                """, this::aDominio, carpetaPadreId.valor());
    }

    @Override
    @Transactional(readOnly = true)
    public List<CarpetaBiblioteca> listarVisiblesDe(BibliotecaId bibliotecaId) {
        return jdbc.query("""
                SELECT * FROM biblioteca.carpeta_biblioteca
                 WHERE biblioteca_documental_id = ? AND estado = 'VISIBLE'
                 ORDER BY ruta
                """, this::aDominio, bibliotecaId.valor());
    }

    @Override
    @Transactional(readOnly = true)
    public boolean esAncestroOIgual(CarpetaId posibleAncestro, CarpetaId carpeta) {
        Boolean resultado = jdbc.queryForObject("""
                SELECT EXISTS (
                    SELECT 1
                      FROM biblioteca.carpeta_biblioteca hijo
                      JOIN biblioteca.carpeta_biblioteca ancestro ON ancestro.id = ?
                     WHERE hijo.id = ? AND hijo.ruta LIKE ancestro.ruta || '%'
                )
                """, Boolean.class, posibleAncestro.valor(), carpeta.valor());
        return Boolean.TRUE.equals(resultado);
    }

    @Override
    public void mover(CarpetaId id, CarpetaId nuevoPadreId) {
        String rutaAntigua = jdbc.queryForObject(
                "SELECT ruta FROM biblioteca.carpeta_biblioteca WHERE id = ?", String.class, id.valor());
        String rutaNuevoPadre = jdbc.queryForObject(
                "SELECT ruta FROM biblioteca.carpeta_biblioteca WHERE id = ?", String.class, nuevoPadreId.valor());
        String rutaNueva = rutaNuevoPadre + id.valor() + "/";

        jdbc.update("UPDATE biblioteca.carpeta_biblioteca SET carpeta_padre_id = ? WHERE id = ?",
                nuevoPadreId.valor(), id.valor());

        // Alcanza a la carpeta movida y a toda su descendencia en la misma
        // sentencia: todas sus rutas empiezan por rutaAntigua.
        jdbc.update("""
                UPDATE biblioteca.carpeta_biblioteca
                   SET ruta = ? || substring(ruta from ?)
                 WHERE ruta LIKE ? || '%'
                """, rutaNueva, rutaAntigua.length() + 1, rutaAntigua);
    }

    @Override
    @Transactional(readOnly = true)
    public long contarArchivosVisiblesDebajo(CarpetaId carpetaId) {
        Long total = jdbc.queryForObject("""
                SELECT COUNT(*)
                  FROM biblioteca.archivo_biblioteca a
                  JOIN biblioteca.carpeta_biblioteca c ON c.id = a.carpeta_biblioteca_id
                  JOIN biblioteca.carpeta_biblioteca raiz ON raiz.id = ?
                 WHERE a.estado = 'VISIBLE' AND c.ruta LIKE raiz.ruta || '%'
                """, Long.class, carpetaId.valor());
        return total == null ? 0 : total;
    }

    private CarpetaBiblioteca aDominio(ResultSet rs, int fila) throws SQLException {
        long padreId = rs.getLong("carpeta_padre_id");
        boolean esRaiz = rs.wasNull();
        return CarpetaBiblioteca.rehidratar(
                CarpetaId.de(rs.getLong("id")),
                BibliotecaId.de(rs.getLong("biblioteca_documental_id")),
                esRaiz ? null : CarpetaId.de(padreId),
                rs.getString("nombre"),
                EstadoDeVisibilidad.valueOf(rs.getString("estado")));
    }
}
