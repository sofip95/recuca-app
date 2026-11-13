package co.recuca.arranque.persistencia;

import co.recuca.compartido.dominio.ArchivoAlmacenado;
import co.recuca.contratos.aplicacion.puerto.PlantillaDeContratoRepositorio;
import co.recuca.contratos.dominio.CampoDePlantilla;
import co.recuca.contratos.dominio.PlantillaContratoId;
import co.recuca.contratos.dominio.PlantillaDeContrato;
import co.recuca.contratos.dominio.TipoContrato;
import co.recuca.contratos.dominio.VersionDePlantilla;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

/**
 * Persistencia de las plantillas de contrato, sus versiones y sus campos
 * variables (CU-036, DEC-202), sobre las tablas que V5 dejó creadas desde el
 * diseño original. SQL directo, mismo criterio que {@code AuditorJdbc}: tres
 * tablas pequeñas que se escriben siempre juntas.
 */
@Repository
@Transactional
public class PlantillaDeContratoJdbc implements PlantillaDeContratoRepositorio {

    private final JdbcTemplate jdbc;

    public PlantillaDeContratoJdbc(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    private static final RowMapper<PlantillaDeContrato> PLANTILLA = (rs, i) -> PlantillaDeContrato.rehidratar(
            PlantillaContratoId.de(rs.getLong("id")), rs.getString("nombre"),
            TipoContrato.valueOf(rs.getString("tipo_contrato_aplicable")),
            PlantillaDeContrato.Estado.valueOf(rs.getString("estado")));

    @Override
    public PlantillaDeContrato guardar(PlantillaDeContrato plantilla) {
        if (plantilla.id().isPresent()) {
            jdbc.update("UPDATE contratos.plantilla_contrato SET estado = ? WHERE id = ?",
                    plantilla.estado().name(), plantilla.id().get().valor());
            return plantilla;
        }
        Long id = jdbc.queryForObject("""
                INSERT INTO contratos.plantilla_contrato (nombre, tipo_contrato_aplicable, estado)
                VALUES (?, ?, ?) RETURNING id
                """, Long.class, plantilla.nombre(), plantilla.tipoAplicable().name(), plantilla.estado().name());
        return PlantillaDeContrato.rehidratar(PlantillaContratoId.de(id), plantilla.nombre(),
                plantilla.tipoAplicable(), plantilla.estado());
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<PlantillaDeContrato> porId(PlantillaContratoId id) {
        return jdbc.query("SELECT * FROM contratos.plantilla_contrato WHERE id = ?", PLANTILLA, id.valor())
                .stream().findFirst();
    }

    @Override
    @Transactional(readOnly = true)
    public boolean existeConNombre(String nombre) {
        Integer n = jdbc.queryForObject("SELECT count(*) FROM contratos.plantilla_contrato WHERE lower(nombre) = lower(?)",
                Integer.class, nombre);
        return n != null && n > 0;
    }

    @Override
    @Transactional(readOnly = true)
    public List<PlantillaDeContrato> todas() {
        return jdbc.query("SELECT * FROM contratos.plantilla_contrato ORDER BY nombre", PLANTILLA);
    }

    @Override
    @Transactional(readOnly = true)
    public List<PlantillaDeContrato> activasPara(TipoContrato tipo) {
        return jdbc.query("""
                SELECT * FROM contratos.plantilla_contrato
                 WHERE estado = 'ACTIVO' AND tipo_contrato_aplicable = ? ORDER BY nombre
                """, PLANTILLA, tipo.name());
    }

    @Override
    public VersionDePlantilla agregarVersion(VersionDePlantilla v) {
        // Antes de insertar, para que nunca coexistan dos vigentes
        // (uq_version_plantilla_vigente), ni dentro de esta transacción.
        jdbc.update("UPDATE contratos.version_plantilla SET vigente = false WHERE plantilla_contrato_id = ? AND vigente",
                v.plantillaId().valor());
        Long id = jdbc.queryForObject("""
                INSERT INTO contratos.version_plantilla (plantilla_contrato_id, numero, archivo_ruta,
                       archivo_nombre_original, archivo_formato, archivo_tamano_bytes, archivo_hash, creada_en, vigente)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, true) RETURNING id
                """, Long.class, v.plantillaId().valor(), (short) v.numero(), v.archivo().ruta(),
                v.archivo().nombreOriginal(), v.archivo().formato(), v.archivo().tamanoBytes(), v.archivo().hash(),
                java.sql.Timestamp.from(v.creadaEn()));
        for (CampoDePlantilla c : v.campos()) {
            jdbc.update("INSERT INTO contratos.campo_variable_plantilla (version_plantilla_id, codigo_campo, origen) "
                    + "VALUES (?, ?, ?)", id, c.codigo(), c.origen().name());
        }
        return new VersionDePlantilla(id, v.plantillaId(), v.numero(), v.archivo(), v.creadaEn(), true, v.campos());
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<VersionDePlantilla> versionVigenteDe(PlantillaContratoId id) {
        return jdbc.query("SELECT * FROM contratos.version_plantilla WHERE plantilla_contrato_id = ? AND vigente",
                this::version, id.valor()).stream().findFirst();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<VersionDePlantilla> versionPorId(long versionId) {
        return jdbc.query("SELECT * FROM contratos.version_plantilla WHERE id = ?", this::version, versionId)
                .stream().findFirst();
    }

    @Override
    @Transactional(readOnly = true)
    public List<VersionDePlantilla> versionesDe(PlantillaContratoId id) {
        return jdbc.query("SELECT * FROM contratos.version_plantilla WHERE plantilla_contrato_id = ? ORDER BY numero DESC",
                this::version, id.valor());
    }

    private VersionDePlantilla version(ResultSet rs, int i) throws SQLException {
        long id = rs.getLong("id");
        List<CampoDePlantilla> campos = jdbc.query(
                "SELECT codigo_campo FROM contratos.campo_variable_plantilla WHERE version_plantilla_id = ? "
                + "ORDER BY codigo_campo",
                (r, j) -> r.getString(1), id).stream()
                .map(c -> CampoDePlantilla.porCodigo(c).orElseThrow(
                        () -> new IllegalStateException("Campo de plantilla desconocido en la base: " + c)))
                .toList();
        return new VersionDePlantilla(id, PlantillaContratoId.de(rs.getLong("plantilla_contrato_id")),
                rs.getShort("numero"),
                new ArchivoAlmacenado(rs.getString("archivo_ruta"), rs.getString("archivo_nombre_original"),
                        rs.getString("archivo_formato"), rs.getLong("archivo_tamano_bytes"),
                        rs.getString("archivo_hash")),
                rs.getTimestamp("creada_en").toInstant(), rs.getBoolean("vigente"), campos);
    }
}
