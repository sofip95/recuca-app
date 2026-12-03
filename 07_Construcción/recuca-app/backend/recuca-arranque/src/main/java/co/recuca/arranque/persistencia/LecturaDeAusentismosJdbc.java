package co.recuca.arranque.persistencia;

import co.recuca.reportes.aplicacion.puerto.LecturaDeAusentismos;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

/**
 * CU-117 · el reporte de ausentismos por periodo (M13, DEC-204), leído
 * directamente de {@code novedades.novedad_ausentismo} con el empleado, su
 * cargo y su periodo laboral. Solo lectura.
 *
 * <p>El código de enfermedad va cifrado con pgcrypto (criterio C10) y solo se
 * descifra en {@link #detalle}: la tabla del reporte nunca lo lleva. Usa la
 * misma clave que {@code NovedadAdaptador}.</p>
 */
@Repository
@Transactional(readOnly = true)
public class LecturaDeAusentismosJdbc implements LecturaDeAusentismos {

    private static final String COLUMNAS_DE_LA_FILA = """
            n.id AS novedad_id, n.empleado_id, (e.nombres || ' ' || e.apellidos) AS nombre_empleado,
            e.identidad_numero AS cedula, c.nombre AS cargo, c.area_dependencia AS area,
            n.tipo, n.fecha_inicio, n.fecha_fin, n.dias_habiles, n.dias_totales, n.estado, n.remunerada,
            EXISTS (SELECT 1 FROM novedades.soporte_novedad s
                     WHERE s.novedad_ausentismo_id = n.id AND s.vigente) AS tiene_soporte,
            (pl.estado = 'VIGENTE') AS del_periodo_vigente
            """;

    private static final String ORIGEN = """
              FROM novedades.novedad_ausentismo n
              JOIN empleados.empleado e ON e.id = n.empleado_id
              JOIN empleados.periodo_laboral pl ON pl.id = n.periodo_laboral_id
              LEFT JOIN empleados.cargo c ON c.id = e.cargo_id
            """;

    private final NamedParameterJdbcTemplate jdbc;
    private final String claveDeCifrado;

    public LecturaDeAusentismosJdbc(NamedParameterJdbcTemplate jdbc,
                                    @Value("${recuca.cifrado.clave-datos-sensibles}") String claveDeCifrado) {
        this.jdbc = jdbc;
        this.claveDeCifrado = claveDeCifrado;
    }

    @Override
    public List<FilaDeAusentismo> novedadesDelPeriodo(Filtro f) {
        MapSqlParameterSource p = new MapSqlParameterSource()
                .addValue("desde", f.rango().desde())
                .addValue("hasta", f.rango().hasta());
        StringBuilder sql = new StringBuilder("SELECT ").append(COLUMNAS_DE_LA_FILA).append(ORIGEN)
                .append(" WHERE n.periodo && daterange(:desde, :hasta, '[]')");

        if (!f.tipos().isEmpty()) {
            sql.append(" AND n.tipo IN (:tipos)");
            p.addValue("tipos", f.tipos());
        }
        if (f.estado() != null) {
            sql.append(" AND n.estado = :estado");
            p.addValue("estado", f.estado());
        }
        if (f.cargoId() != null) {
            sql.append(" AND e.cargo_id = :cargoId");
            p.addValue("cargoId", f.cargoId());
        }
        if (f.area() != null) {
            sql.append(" AND c.area_dependencia = :area");
            p.addValue("area", f.area());
        }
        if (f.empleadoId() != null) {
            sql.append(" AND n.empleado_id = :empleadoId");
            p.addValue("empleadoId", f.empleadoId());
        }
        if (!f.incluirPeriodosAnteriores()) {
            // RN-13 · por defecto, el vínculo vigente de cada empleado: deja
            // fuera a los retirados y lo de vínculos anteriores de un reingresado.
            sql.append(" AND pl.estado = 'VIGENTE'");
        }
        sql.append(" ORDER BY n.fecha_inicio, e.apellidos, e.nombres, n.id");

        return jdbc.query(sql.toString(), p, (rs, i) -> fila(rs));
    }

    @Override
    public Optional<DetalleDeNovedad> detalle(long novedadId) {
        List<DetalleDeNovedad> encontrados = jdbc.query("SELECT " + COLUMNAS_DE_LA_FILA + """
                       , n.motivo, n.entidad_expedidora, n.origen, n.motivo_resolucion, n.creada_en,
                       CASE WHEN n.codigo_enfermedad IS NULL THEN NULL
                            ELSE pgp_sym_decrypt(n.codigo_enfermedad, CAST(:clave AS text)) END AS codigo_enfermedad
                """ + ORIGEN + " WHERE n.id = :id",
                new MapSqlParameterSource("id", novedadId).addValue("clave", claveDeCifrado),
                (rs, i) -> new DetalleDeNovedad(fila(rs), rs.getString("motivo"), rs.getString("codigo_enfermedad"),
                        rs.getString("entidad_expedidora"), rs.getString("origen"),
                        rs.getString("motivo_resolucion"), rs.getTimestamp("creada_en").toInstant(),
                        soportesDe(novedadId)));
        return encontrados.stream().findFirst();
    }

    private List<Soporte> soportesDe(long novedadId) {
        return jdbc.query("""
                SELECT numero, archivo_nombre_original, archivo_formato, archivo_tamano_bytes, fecha_carga, vigente
                  FROM novedades.soporte_novedad
                 WHERE novedad_ausentismo_id = :id
                 ORDER BY numero DESC
                """, new MapSqlParameterSource("id", novedadId),
                (rs, i) -> new Soporte(rs.getInt("numero"), rs.getString("archivo_nombre_original"),
                        rs.getString("archivo_formato"), rs.getLong("archivo_tamano_bytes"),
                        rs.getTimestamp("fecha_carga").toInstant(), rs.getBoolean("vigente")));
    }

    private static FilaDeAusentismo fila(ResultSet rs) throws SQLException {
        return new FilaDeAusentismo(
                rs.getLong("novedad_id"), rs.getLong("empleado_id"), rs.getString("nombre_empleado"),
                rs.getString("cedula"), rs.getString("cargo"), rs.getString("area"), rs.getString("tipo"),
                rs.getDate("fecha_inicio").toLocalDate(), rs.getDate("fecha_fin").toLocalDate(),
                rs.getBigDecimal("dias_habiles"), rs.getBigDecimal("dias_totales"), rs.getString("estado"),
                rs.getBoolean("remunerada"), rs.getBoolean("tiene_soporte"), rs.getBoolean("del_periodo_vigente"));
    }
}
