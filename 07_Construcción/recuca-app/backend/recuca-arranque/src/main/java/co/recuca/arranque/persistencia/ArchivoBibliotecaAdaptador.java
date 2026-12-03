package co.recuca.arranque.persistencia;

import co.recuca.biblioteca.aplicacion.puerto.ArchivoRepositorio;
import co.recuca.biblioteca.dominio.ArchivoBiblioteca;
import co.recuca.biblioteca.dominio.ArchivoId;
import co.recuca.biblioteca.dominio.CarpetaId;
import co.recuca.biblioteca.dominio.EstadoDeVisibilidad;
import co.recuca.biblioteca.dominio.VersionArchivo;
import co.recuca.biblioteca.dominio.VersionArchivoId;
import co.recuca.compartido.dominio.ArchivoAlmacenado;
import co.recuca.compartido.dominio.CuentaAccesoId;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.util.List;
import java.util.Optional;

/**
 * CU-109, CU-110 · persistencia de {@code biblioteca.archivo_biblioteca} y
 * {@code biblioteca.version_archivo}.
 *
 * <p><b>El privilegio sobre {@code version_archivo} es angosto a propósito
 * (V12):</b> {@code recuca_app} solo tiene {@code UPDATE} sobre la columna
 * {@code vigente}, mismo criterio que {@code version_documento} en M03. Por
 * eso {@link #agregarVersion} marca la anterior como no vigente con una
 * sentencia dirigida solo a esa columna, nunca reescribiendo la fila
 * completa.</p>
 */
@Repository
@Transactional
public class ArchivoBibliotecaAdaptador implements ArchivoRepositorio {

    private final JdbcTemplate jdbc;

    public ArchivoBibliotecaAdaptador(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<ArchivoBiblioteca> porNombreEnCarpeta(CarpetaId carpetaId, String nombre) {
        return jdbc.query("""
                SELECT * FROM biblioteca.archivo_biblioteca
                 WHERE carpeta_biblioteca_id = ? AND nombre = ? AND estado = 'VISIBLE'
                """, this::aDominioArchivo, carpetaId.valor(), nombre).stream().findFirst();
    }

    @Override
    public ArchivoBiblioteca crear(ArchivoBiblioteca nuevo) {
        Long id = jdbc.queryForObject("""
                INSERT INTO biblioteca.archivo_biblioteca (carpeta_biblioteca_id, nombre, estado)
                VALUES (?, ?, ?)
                RETURNING id
                """, Long.class, nuevo.carpetaId().valor(), nuevo.nombre(), nuevo.estado().name());
        return ArchivoBiblioteca.rehidratar(ArchivoId.de(id), nuevo.carpetaId(), nuevo.nombre(), nuevo.estado());
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<ArchivoBiblioteca> porId(ArchivoId id) {
        return jdbc.query("SELECT * FROM biblioteca.archivo_biblioteca WHERE id = ?",
                this::aDominioArchivo, id.valor()).stream().findFirst();
    }

    @Override
    @Transactional(readOnly = true)
    public List<ArchivoBiblioteca> archivosDeCarpeta(CarpetaId carpetaId, boolean incluirRetirados) {
        String filtroEstado = incluirRetirados ? "" : " AND estado = 'VISIBLE'";
        return jdbc.query("""
                SELECT * FROM biblioteca.archivo_biblioteca
                 WHERE carpeta_biblioteca_id = ?""" + filtroEstado + """

                 ORDER BY nombre
                """, this::aDominioArchivo, carpetaId.valor());
    }

    @Override
    public VersionArchivo agregarVersion(VersionArchivo version) {
        // INV: nunca coexisten dos vigentes. Se marca la anterior antes de
        // insertar la nueva, dirigido solo a la columna que el privilegio
        // real permite tocar (V12).
        jdbc.update("""
                UPDATE biblioteca.version_archivo SET vigente = false
                 WHERE archivo_biblioteca_id = ? AND vigente = true
                """, version.archivoId().valor());

        Long id = jdbc.queryForObject("""
                INSERT INTO biblioteca.version_archivo
                    (archivo_biblioteca_id, numero, archivo_ruta, archivo_nombre_original, archivo_formato,
                     archivo_tamano_bytes, archivo_hash, fecha_carga, cargado_por, vigente)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, true)
                RETURNING id
                """, Long.class,
                version.archivoId().valor(), version.numero(), version.archivo().ruta(),
                version.archivo().nombreOriginal(), version.archivo().formato(), version.archivo().tamanoBytes(),
                version.archivo().hash(), Timestamp.from(version.fechaCarga()),
                version.cargadoPor().map(CuentaAccesoId::valor).orElse(null));

        return VersionArchivo.rehidratar(VersionArchivoId.de(id), version.archivoId(), version.numero(),
                version.archivo(), version.fechaCarga(), version.cargadoPor().orElse(null), true);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<VersionArchivo> versionVigenteDe(ArchivoId archivoId) {
        return jdbc.query("""
                SELECT * FROM biblioteca.version_archivo WHERE archivo_biblioteca_id = ? AND vigente = true
                """, this::aDominioVersion, archivoId.valor()).stream().findFirst();
    }

    @Override
    @Transactional(readOnly = true)
    public List<VersionArchivo> versionesDe(ArchivoId archivoId) {
        return jdbc.query("""
                SELECT * FROM biblioteca.version_archivo WHERE archivo_biblioteca_id = ? ORDER BY numero DESC
                """, this::aDominioVersion, archivoId.valor());
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<VersionArchivo> versionPorNumero(ArchivoId archivoId, int numero) {
        return jdbc.query("""
                SELECT * FROM biblioteca.version_archivo WHERE archivo_biblioteca_id = ? AND numero = ?
                """, this::aDominioVersion, archivoId.valor(), numero).stream().findFirst();
    }

    private ArchivoBiblioteca aDominioArchivo(ResultSet rs, int fila) throws SQLException {
        return ArchivoBiblioteca.rehidratar(
                ArchivoId.de(rs.getLong("id")),
                CarpetaId.de(rs.getLong("carpeta_biblioteca_id")),
                rs.getString("nombre"),
                EstadoDeVisibilidad.valueOf(rs.getString("estado")));
    }

    private VersionArchivo aDominioVersion(ResultSet rs, int fila) throws SQLException {
        long cargadoPor = rs.getLong("cargado_por");
        boolean sinCargadoPor = rs.wasNull();
        return VersionArchivo.rehidratar(
                VersionArchivoId.de(rs.getLong("id")),
                ArchivoId.de(rs.getLong("archivo_biblioteca_id")),
                rs.getInt("numero"),
                new ArchivoAlmacenado(rs.getString("archivo_ruta"), rs.getString("archivo_nombre_original"),
                        rs.getString("archivo_formato"), rs.getLong("archivo_tamano_bytes"),
                        rs.getString("archivo_hash")),
                rs.getTimestamp("fecha_carga").toInstant(),
                sinCargadoPor ? null : CuentaAccesoId.de(cargadoPor),
                rs.getBoolean("vigente"));
    }
}
