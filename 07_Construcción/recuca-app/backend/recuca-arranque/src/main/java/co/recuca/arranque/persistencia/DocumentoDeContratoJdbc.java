package co.recuca.arranque.persistencia;

import co.recuca.compartido.dominio.ArchivoAlmacenado;
import co.recuca.compartido.dominio.CuentaAccesoId;
import co.recuca.contratos.aplicacion.puerto.DocumentoDeContratoRepositorio;
import co.recuca.contratos.dominio.ContratoId;
import co.recuca.contratos.dominio.DocumentoDeContrato;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

/**
 * Persistencia de {@code contratos.documento_contrato} (CU-034, DEC-202).
 * {@code recuca_app} solo puede actualizar la columna {@code vigente} de esta
 * tabla (V12): el documento generado es inmutable.
 */
@Repository
@Transactional
public class DocumentoDeContratoJdbc implements DocumentoDeContratoRepositorio {

    private final JdbcTemplate jdbc;

    public DocumentoDeContratoJdbc(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    private static final RowMapper<DocumentoDeContrato> FILA = (rs, i) -> {
        long generadoPor = rs.getLong("generado_por");
        boolean sinAutor = rs.wasNull();
        return new DocumentoDeContrato(rs.getLong("id"), ContratoId.de(rs.getLong("contrato_id")),
                rs.getShort("numero"), rs.getLong("version_plantilla_id"),
                new ArchivoAlmacenado(rs.getString("archivo_ruta"), rs.getString("archivo_nombre_original"),
                        rs.getString("archivo_formato"), rs.getLong("archivo_tamano_bytes"),
                        rs.getString("archivo_hash")),
                rs.getTimestamp("generado_en").toInstant(),
                sinAutor ? null : CuentaAccesoId.de(generadoPor),
                rs.getBoolean("vigente"));
    };

    @Override
    public DocumentoDeContrato agregar(DocumentoDeContrato d) {
        jdbc.update("UPDATE contratos.documento_contrato SET vigente = false WHERE contrato_id = ? AND vigente",
                d.contratoId().valor());
        Long id = jdbc.queryForObject("""
                INSERT INTO contratos.documento_contrato (contrato_id, numero, version_plantilla_id, archivo_ruta,
                       archivo_nombre_original, archivo_formato, archivo_tamano_bytes, archivo_hash, generado_en,
                       generado_por, vigente)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, true) RETURNING id
                """, Long.class, d.contratoId().valor(), (short) d.numero(), d.versionPlantillaId(),
                d.archivo().ruta(), d.archivo().nombreOriginal(), d.archivo().formato(), d.archivo().tamanoBytes(),
                d.archivo().hash(), java.sql.Timestamp.from(d.generadoEn()),
                d.generadoPor() == null ? null : d.generadoPor().valor());
        return new DocumentoDeContrato(id, d.contratoId(), d.numero(), d.versionPlantillaId(), d.archivo(),
                d.generadoEn(), d.generadoPor(), true);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<DocumentoDeContrato> vigenteDe(ContratoId contratoId) {
        return jdbc.query("SELECT * FROM contratos.documento_contrato WHERE contrato_id = ? AND vigente", FILA,
                contratoId.valor()).stream().findFirst();
    }

    @Override
    @Transactional(readOnly = true)
    public List<DocumentoDeContrato> deContrato(ContratoId contratoId) {
        return jdbc.query("SELECT * FROM contratos.documento_contrato WHERE contrato_id = ? ORDER BY numero DESC",
                FILA, contratoId.valor());
    }
}
