package co.recuca.arranque.persistencia;

import co.recuca.compartido.dominio.ArchivoAlmacenado;
import co.recuca.compartido.dominio.CuentaAccesoId;
import co.recuca.compartido.dominio.EmpleadoId;
import co.recuca.firma.aplicacion.puerto.SolicitudDeFirmaRepositorio;
import co.recuca.firma.dominio.EstadoDeLaSolicitud;
import co.recuca.firma.dominio.EstadoIndividualDeFirma;
import co.recuca.firma.dominio.EvidenciaDeFirma;
import co.recuca.firma.dominio.Firmante;
import co.recuca.firma.dominio.SolicitudDeFirma;
import co.recuca.firma.dominio.SolicitudDeFirmaId;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowCallbackHandler;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * CU-122/123/124 · persistencia de {@code firma.solicitud_firma} y
 * {@code firma.firmante}.
 *
 * <p>{@code guardar} cubre tanto el alta (CU-122) como las transiciones de
 * estado (CU-123): el agregado completo decide en memoria qué cambió —esta
 * clase no reimplementa ninguna regla, solo traduce el estado final del
 * agregado a sentencias SQL. Las columnas de evidencia de
 * {@code firma.firmante} son las únicas que {@code recuca_app} puede
 * actualizar (V12, INV-FIR-11): no hay forma de que este adaptador reescriba
 * nada más, aunque quisiera.</p>
 */
@Repository
@Transactional
public class SolicitudDeFirmaAdaptador implements SolicitudDeFirmaRepositorio {

    private final JdbcTemplate jdbc;

    public SolicitudDeFirmaAdaptador(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public SolicitudDeFirma guardar(SolicitudDeFirma solicitud) {
        if (solicitud.id().isEmpty()) {
            return insertar(solicitud);
        }
        actualizar(solicitud);
        return porId(solicitud.id().get()).orElseThrow();
    }

    private SolicitudDeFirma insertar(SolicitudDeFirma solicitud) {
        ArchivoAlmacenado archivo = solicitud.archivo().orElse(null);
        Long id = jdbc.queryForObject("""
                INSERT INTO firma.solicitud_firma
                    (documento_tipo, documento_id, estado, orden_secuencial, enviada_en, enviada_por,
                     referencia_proveedor, detalle_fallo, nombre_documento,
                     archivo_ruta, archivo_nombre_original, archivo_formato, archivo_tamano_bytes, archivo_hash)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                RETURNING id
                """, Long.class,
                solicitud.documentoTipo(), solicitud.documentoId(), solicitud.estado().name(),
                solicitud.ordenSecuencial(), Timestamp.from(solicitud.enviadaEn()), solicitud.enviadaPor().valor(),
                solicitud.referenciaProveedor().orElse(null), solicitud.detalleFallo().orElse(null),
                solicitud.nombreDocumento().orElse(null),
                archivo == null ? null : archivo.ruta(),
                archivo == null ? null : archivo.nombreOriginal(),
                archivo == null ? null : archivo.formato(),
                archivo == null ? null : archivo.tamanoBytes(),
                archivo == null ? null : archivo.hash());

        for (Firmante f : solicitud.firmantes()) {
            jdbc.update("""
                    INSERT INTO firma.firmante (solicitud_firma_id, cuenta_acceso_id, orden, estado, notificado_en)
                    VALUES (?, ?, ?, ?, ?)
                    """, id, f.cuentaId().valor(), f.orden(), f.estado().name(),
                    f.notificadoEn().map(Timestamp::from).orElse(null));
        }

        return porId(SolicitudDeFirmaId.de(id)).orElseThrow();
    }

    private void actualizar(SolicitudDeFirma solicitud) {
        long id = solicitud.id().orElseThrow().valor();
        ArchivoAlmacenado firmado = solicitud.archivoFirmado().orElse(null);
        jdbc.update("""
                UPDATE firma.solicitud_firma
                   SET estado = ?,
                       archivo_firmado_ruta = ?, archivo_firmado_nombre_original = ?, archivo_firmado_formato = ?,
                       archivo_firmado_tamano_bytes = ?, archivo_firmado_hash = ?
                 WHERE id = ?
                """,
                solicitud.estado().name(),
                firmado == null ? null : firmado.ruta(),
                firmado == null ? null : firmado.nombreOriginal(),
                firmado == null ? null : firmado.formato(),
                firmado == null ? null : firmado.tamanoBytes(),
                firmado == null ? null : firmado.hash(),
                id);

        for (Firmante f : solicitud.firmantes()) {
            EvidenciaDeFirma e = f.evidencia().orElse(null);
            jdbc.update("""
                    UPDATE firma.firmante
                       SET estado = ?, evidencia_identidad = ?, evidencia_fecha_hora = ?,
                           evidencia_datos_proveedor = ?::jsonb, evidencia_huella_documento = ?, motivo_rechazo = ?
                     WHERE solicitud_firma_id = ? AND cuenta_acceso_id = ?
                    """,
                    f.estado().name(),
                    e == null ? null : e.identidad(),
                    e == null ? null : Timestamp.from(e.fechaHora()),
                    e == null ? null : e.datosProveedorJson(),
                    e == null ? null : e.huellaDocumento(),
                    f.motivoRechazo().orElse(null),
                    id, f.cuentaId().valor());
        }
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<SolicitudDeFirma> porId(SolicitudDeFirmaId id) {
        return cargar("WHERE sf.id = ?", id.valor()).stream().findFirst();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<SolicitudDeFirma> porReferenciaProveedor(String referenciaProveedor) {
        return cargar("WHERE sf.referencia_proveedor = ?", referenciaProveedor).stream().findFirst();
    }

    @Override
    @Transactional(readOnly = true)
    public boolean existeVigenteSobre(String documentoTipo, long documentoId) {
        Boolean existe = jdbc.queryForObject("""
                SELECT EXISTS (
                    SELECT 1 FROM firma.solicitud_firma
                     WHERE documento_tipo = ? AND documento_id = ? AND estado = 'PENDIENTE_DE_FIRMA'
                )
                """, Boolean.class, documentoTipo, documentoId);
        return Boolean.TRUE.equals(existe);
    }

    @Override
    @Transactional(readOnly = true)
    public List<SolicitudDeFirma> pendientesDeActualizacion() {
        return cargar("WHERE sf.estado = 'PENDIENTE_DE_FIRMA'");
    }

    @Override
    @Transactional(readOnly = true)
    public List<SolicitudDeFirma> firmadasSinCopiaFirmada() {
        return cargar("WHERE sf.estado = 'FIRMADO' AND sf.archivo_firmado_ruta IS NULL");
    }

    @Override
    @Transactional(readOnly = true)
    public List<SolicitudDeFirma> porFirmante(CuentaAccesoId cuentaId) {
        return cargar("""
                WHERE sf.id IN (SELECT solicitud_firma_id FROM firma.firmante WHERE cuenta_acceso_id = ?)
                """, cuentaId.valor());
    }

    @Override
    @Transactional(readOnly = true)
    public List<SolicitudDeFirma> todas() {
        return cargar("");
    }

    @Override
    public List<SolicitudDeFirma> cancelarPendientesPorRetiro(EmpleadoId empleadoId) {
        List<Long> ids = jdbc.queryForList("""
                UPDATE firma.solicitud_firma SET estado = 'CANCELADA_POR_RETIRO'
                 WHERE estado = 'PENDIENTE_DE_FIRMA'
                   AND id IN (
                       SELECT f.solicitud_firma_id FROM firma.firmante f
                       JOIN seguridad.cuenta_acceso ca ON ca.id = f.cuenta_acceso_id
                       WHERE ca.empleado_id = ?
                   )
             RETURNING id
                """, Long.class, empleadoId.valor());

        if (ids.isEmpty()) {
            return List.of();
        }
        Long[] idsArray = ids.toArray(new Long[0]);
        jdbc.update("""
                UPDATE firma.firmante SET estado = 'CANCELADO'
                 WHERE estado = 'PENDIENTE'
                   AND solicitud_firma_id = ANY (?)
                """, ps -> ps.setArray(1, ps.getConnection().createArrayOf("bigint", idsArray)));

        return ids.stream().map(id -> porId(SolicitudDeFirmaId.de(id)).orElseThrow()).toList();
    }

    private List<SolicitudDeFirma> cargar(String filtro, Object... parametros) {
        List<Long> ids = jdbc.queryForList("SELECT sf.id FROM firma.solicitud_firma sf " + filtro + " ORDER BY sf.id",
                Long.class, parametros);
        if (ids.isEmpty()) {
            return List.of();
        }
        return cargarVarias(ids);
    }

    /**
     * Carga cabeceras y firmantes de varias solicitudes en dos consultas
     * (hallazgo de revisión): antes {@code cargar} llamaba a una versión por
     * id de este método (2 consultas cada una), un patrón N+1 que en el
     * sondeo programado cada 5 minutos ({@code pendientesDeActualizacion})
     * multiplicaba las idas y vueltas a la base por el número de solicitudes
     * pendientes.
     */
    private List<SolicitudDeFirma> cargarVarias(List<Long> ids) {
        Long[] idsArray = ids.toArray(new Long[0]);

        Map<Long, FilaCabecera> cabeceras = new LinkedHashMap<>();
        jdbc.query("SELECT * FROM firma.solicitud_firma WHERE id = ANY (?)",
                ps -> ps.setArray(1, ps.getConnection().createArrayOf("bigint", idsArray)),
                (RowCallbackHandler) rs -> cabeceras.put(rs.getLong("id"), aCabecera(rs, 0)));

        Map<Long, List<Firmante>> firmantesPorSolicitud = new LinkedHashMap<>();
        jdbc.query("""
                SELECT * FROM firma.firmante WHERE solicitud_firma_id = ANY (?) ORDER BY solicitud_firma_id, orden
                """,
                ps -> ps.setArray(1, ps.getConnection().createArrayOf("bigint", idsArray)),
                (RowCallbackHandler) rs -> firmantesPorSolicitud
                        .computeIfAbsent(rs.getLong("solicitud_firma_id"), k -> new ArrayList<>())
                        .add(aFirmante(rs, 0)));

        List<SolicitudDeFirma> resultado = new ArrayList<>();
        for (Long id : ids) {
            FilaCabecera cabecera = cabeceras.get(id);
            List<Firmante> firmantes = firmantesPorSolicitud.getOrDefault(id, List.of());
            resultado.add(SolicitudDeFirma.existente(SolicitudDeFirmaId.de(id), cabecera.documentoTipo(),
                    cabecera.documentoId(), cabecera.estado(), cabecera.ordenSecuencial(), firmantes,
                    cabecera.enviadaEn(), cabecera.enviadaPor(), cabecera.referenciaProveedor(),
                    cabecera.detalleFallo(), cabecera.nombreDocumento(), cabecera.archivo(),
                    cabecera.archivoFirmado()));
        }
        return resultado;
    }

    /** Solo los escalares de {@code solicitud_firma}: los firmantes se cargan y arman aparte. */
    private record FilaCabecera(String documentoTipo, long documentoId, EstadoDeLaSolicitud estado,
                                boolean ordenSecuencial, Instant enviadaEn, CuentaAccesoId enviadaPor,
                                String referenciaProveedor, String detalleFallo, String nombreDocumento,
                                ArchivoAlmacenado archivo, ArchivoAlmacenado archivoFirmado) {}

    private FilaCabecera aCabecera(ResultSet rs, int fila) throws SQLException {
        ArchivoAlmacenado archivo = archivo(rs, "archivo_");
        ArchivoAlmacenado archivoFirmado = archivo(rs, "archivo_firmado_");
        return new FilaCabecera(
                rs.getString("documento_tipo"),
                rs.getLong("documento_id"),
                EstadoDeLaSolicitud.valueOf(rs.getString("estado")),
                rs.getBoolean("orden_secuencial"),
                rs.getTimestamp("enviada_en").toInstant(),
                CuentaAccesoId.de(rs.getLong("enviada_por")),
                rs.getString("referencia_proveedor"),
                rs.getString("detalle_fallo"),
                rs.getString("nombre_documento"),
                archivo,
                archivoFirmado);
    }

    /** Las cinco columnas {@code archivo_*} (V17) o {@code archivo_firmado_*} (V29, DEC-206). */
    private static ArchivoAlmacenado archivo(ResultSet rs, String prefijo) throws SQLException {
        String ruta = rs.getString(prefijo + "ruta");
        return ruta == null ? null : new ArchivoAlmacenado(
                ruta,
                rs.getString(prefijo + "nombre_original"),
                rs.getString(prefijo + "formato"),
                rs.getLong(prefijo + "tamano_bytes"),
                rs.getString(prefijo + "hash"));
    }

    private Firmante aFirmante(ResultSet rs, int fila) throws SQLException {
        EstadoIndividualDeFirma estado = EstadoIndividualDeFirma.valueOf(rs.getString("estado"));
        Timestamp notificadoEn = rs.getTimestamp("notificado_en");
        Timestamp fechaFirma = rs.getTimestamp("evidencia_fecha_hora");
        EvidenciaDeFirma evidencia = fechaFirma == null ? null : new EvidenciaDeFirma(
                rs.getString("evidencia_identidad"), fechaFirma.toInstant(),
                rs.getString("evidencia_datos_proveedor"), rs.getString("evidencia_huella_documento"));
        return Firmante.existente(
                CuentaAccesoId.de(rs.getLong("cuenta_acceso_id")),
                rs.getInt("orden"),
                estado,
                notificadoEn == null ? null : notificadoEn.toInstant(),
                evidencia,
                rs.getString("motivo_rechazo"));
    }
}
