package co.recuca.arranque.persistencia;

import co.recuca.compartido.dominio.EmpleadoId;
import co.recuca.compartido.dominio.PeriodoLaboralId;
import co.recuca.novedades.aplicacion.puerto.NovedadRepositorio;
import co.recuca.novedades.dominio.EstadoDeNovedad;
import co.recuca.novedades.dominio.NovedadDeAusentismo;
import co.recuca.novedades.dominio.NovedadId;
import co.recuca.novedades.dominio.OrigenDeNovedad;
import co.recuca.novedades.dominio.TipoDeNovedad;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * Persistencia de {@link NovedadDeAusentismo} ({@code novedades.novedad_ausentismo}).
 *
 * <h2>JDBC, no JPA — mismo motivo que {@code EmpleadoAdaptador}</h2>
 *
 * <p>{@code codigo_enfermedad} es dato de salud (categoría sensible del
 * artículo 5 de la Ley 1581, criterio C10) y va cifrado con pgcrypto. Cifrar
 * y descifrar son funciones del motor que solo pueden invocarse dentro de la
 * sentencia; con JPA harían falta dos sentencias por escritura y dos por
 * lectura. Reutiliza la misma clave de cifrado que M02
 * ({@code recuca.cifrado.clave-datos-sensibles}): una sola clave para todo
 * el dato de salud del sistema, no una por módulo.</p>
 */
@Repository
@Transactional
public class NovedadAdaptador implements NovedadRepositorio {

    private static final String COLUMNAS = """
            id, empleado_id, periodo_laboral_id, tipo, fecha_inicio, fecha_fin,
            dias_habiles, dias_totales, motivo, remunerada,
            CASE WHEN codigo_enfermedad IS NULL THEN NULL
                 ELSE pgp_sym_decrypt(codigo_enfermedad, ?::text) END AS codigo_enfermedad,
            entidad_expedidora, estado, origen, motivo_resolucion, creada_en
            """;

    private final JdbcTemplate jdbc;
    private final String claveDeCifrado;

    public NovedadAdaptador(JdbcTemplate jdbc,
                            @Value("${recuca.cifrado.clave-datos-sensibles}") String claveDeCifrado) {
        this.jdbc = jdbc;
        this.claveDeCifrado = claveDeCifrado;
    }

    @Override
    public NovedadDeAusentismo guardar(NovedadDeAusentismo novedad) {
        if (novedad.id().isPresent()) {
            jdbc.update("""
                    UPDATE novedades.novedad_ausentismo SET
                        dias_habiles = ?, dias_totales = ?, motivo = ?, estado = ?,
                        motivo_resolucion = ?
                    WHERE id = ?
                    """,
                    novedad.diasHabiles().orElse(null), novedad.diasTotales().orElse(null),
                    novedad.motivo().orElse(null), novedad.estado().name(),
                    novedad.motivoResolucion().orElse(null), novedad.id().orElseThrow().valor());
            return novedad;
        }

        Long id = jdbc.queryForObject("""
                INSERT INTO novedades.novedad_ausentismo
                    (empleado_id, periodo_laboral_id, tipo, fecha_inicio, fecha_fin, dias_habiles, dias_totales,
                     motivo, remunerada, codigo_enfermedad, entidad_expedidora, estado, origen, creada_en)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?,
                        CASE WHEN ?::text IS NULL THEN NULL ELSE pgp_sym_encrypt(?::text, ?::text) END,
                        ?, ?, ?, ?)
                RETURNING id
                """, Long.class,
                novedad.empleadoId().valor(), novedad.periodoLaboralId().valor(), novedad.tipo().name(),
                novedad.fechaInicio(), novedad.fechaFin(), novedad.diasHabiles().orElse(null),
                novedad.diasTotales().orElse(null), novedad.motivo().orElse(null), novedad.remunerada(),
                novedad.codigoEnfermedad().orElse(null), novedad.codigoEnfermedad().orElse(null), claveDeCifrado,
                novedad.entidadExpedidora().orElse(null), novedad.estado().name(), novedad.origen().name(),
                Timestamp.from(novedad.creadaEn()));

        return porId(NovedadId.de(id)).orElseThrow();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<NovedadDeAusentismo> porId(NovedadId id) {
        List<NovedadDeAusentismo> filas = jdbc.query(
                "SELECT " + COLUMNAS + " FROM novedades.novedad_ausentismo WHERE id = ?",
                MAPEADOR, claveDeCifrado, id.valor());
        return filas.stream().findFirst();
    }

    @Override
    @Transactional(readOnly = true)
    public List<NovedadDeAusentismo> historialDe(EmpleadoId empleadoId) {
        return jdbc.query(
                "SELECT " + COLUMNAS + " FROM novedades.novedad_ausentismo WHERE empleado_id = ? "
              + "ORDER BY creada_en DESC",
                MAPEADOR, claveDeCifrado, empleadoId.valor());
    }

    @Override
    @Transactional(readOnly = true)
    public List<NovedadDeAusentismo> pendientesDeAprobacion() {
        return jdbc.query(
                "SELECT " + COLUMNAS + " FROM novedades.novedad_ausentismo WHERE estado = 'PENDIENTE' "
              + "ORDER BY creada_en",
                MAPEADOR, claveDeCifrado);
    }

    @Override
    @Transactional(readOnly = true)
    public boolean seSolapaConOtra(EmpleadoId empleadoId, LocalDate fechaInicio, LocalDate fechaFin) {
        Boolean existe = jdbc.queryForObject("""
                SELECT EXISTS (
                    SELECT 1 FROM novedades.novedad_ausentismo
                     WHERE empleado_id = ? AND estado IN ('PENDIENTE', 'APROBADA')
                       AND periodo && daterange(?, ?, '[]')
                )
                """, Boolean.class, empleadoId.valor(), fechaInicio, fechaFin);
        return Boolean.TRUE.equals(existe);
    }

    @Override
    @Transactional(readOnly = true)
    public boolean seSolapaConAprobada(EmpleadoId empleadoId, LocalDate fechaInicio, LocalDate fechaFin) {
        return Boolean.TRUE.equals(jdbc.queryForObject("""
                SELECT EXISTS (
                    SELECT 1 FROM novedades.novedad_ausentismo
                     WHERE empleado_id = ? AND estado = 'APROBADA'
                       AND periodo && daterange(?, ?, '[]')
                )
                """, Boolean.class, empleadoId.valor(), fechaInicio, fechaFin));
    }

    @Override
    @Transactional(readOnly = true)
    public List<NovedadDeAusentismo> vigentesEnFecha(LocalDate fecha) {
        return jdbc.query("""
                SELECT %s FROM novedades.novedad_ausentismo
                 WHERE estado = 'APROBADA' AND periodo @> ?::date
                 ORDER BY empleado_id
                """.formatted(COLUMNAS), MAPEADOR, claveDeCifrado, fecha);
    }

    @Override
    @Transactional(readOnly = true)
    public List<NovedadDeAusentismo> enElMes(YearMonth mes) {
        LocalDate inicioDelMes = mes.atDay(1);
        LocalDate finDelMes = mes.atEndOfMonth();
        return jdbc.query("""
                SELECT %s FROM novedades.novedad_ausentismo
                 WHERE estado = 'APROBADA' AND periodo && daterange(?, ?, '[]')
                 ORDER BY fecha_inicio
                """.formatted(COLUMNAS), MAPEADOR, claveDeCifrado, inicioDelMes, finDelMes);
    }

    @Override
    public List<NovedadDeAusentismo> cancelarPendientesPorRetiro(EmpleadoId empleadoId) {
        List<Long> ids = jdbc.queryForList("""
                UPDATE novedades.novedad_ausentismo
                   SET estado = 'CANCELADA_POR_RETIRO',
                       motivo_resolucion = 'Cancelada automáticamente por el retiro del empleado'
                 WHERE empleado_id = ? AND estado = 'PENDIENTE'
             RETURNING id
                """, Long.class, empleadoId.valor());
        return ids.stream().map(id -> porId(NovedadId.de(id)).orElseThrow()).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public ResumenDeIndicadores resumenDeIndicadores(LocalDate desde, LocalDate hasta, Long cargoId, String area,
                                                     LocalDate hoy) {
        String filtroCargo = """
                AND (?::bigint IS NULL OR e.cargo_id = ?)
                AND (?::text IS NULL OR c.area_dependencia = ?)
                """;

        BigDecimal diasPerdidos = jdbc.queryForObject(("""
                SELECT coalesce(sum(n.dias_totales), 0) FROM novedades.novedad_ausentismo n
                  JOIN empleados.empleado e ON e.id = n.empleado_id
                  LEFT JOIN empleados.cargo c ON c.id = e.cargo_id
                 WHERE n.estado = 'APROBADA' AND n.periodo && daterange(?, ?, '[]')
                """ + filtroCargo), BigDecimal.class, desde, hasta, cargoId, cargoId, area, area);

        Long ausentesHoy = jdbc.queryForObject(("""
                SELECT count(DISTINCT n.empleado_id) FROM novedades.novedad_ausentismo n
                  JOIN empleados.empleado e ON e.id = n.empleado_id
                  LEFT JOIN empleados.cargo c ON c.id = e.cargo_id
                 WHERE n.estado = 'APROBADA' AND n.periodo @> ?::date
                """ + filtroCargo), Long.class, hoy, cargoId, cargoId, area, area);

        Long incapacidadesActivas = jdbc.queryForObject(("""
                SELECT count(*) FROM novedades.novedad_ausentismo n
                  JOIN empleados.empleado e ON e.id = n.empleado_id
                  LEFT JOIN empleados.cargo c ON c.id = e.cargo_id
                 WHERE n.estado = 'APROBADA' AND n.periodo @> ?::date
                   AND n.tipo IN ('INCAPACIDAD_DE_ORIGEN_COMUN', 'ACCIDENTE_DE_TRABAJO', 'ENFERMEDAD_LABORAL')
                """ + filtroCargo), Long.class, hoy, cargoId, cargoId, area, area);

        Long ausenciasInjustificadas = jdbc.queryForObject(("""
                SELECT count(*) FROM novedades.novedad_ausentismo n
                  JOIN empleados.empleado e ON e.id = n.empleado_id
                  LEFT JOIN empleados.cargo c ON c.id = e.cargo_id
                 WHERE n.estado = 'APROBADA' AND n.tipo = 'AUSENCIA_INJUSTIFICADA'
                   AND n.periodo && daterange(?, ?, '[]')
                """ + filtroCargo), Long.class, desde, hasta, cargoId, cargoId, area, area);

        List<CausaDeAusentismo> causas = jdbc.query(("""
                SELECT n.tipo AS tipo, coalesce(sum(n.dias_totales), 0) AS dias, count(*) AS cantidad
                  FROM novedades.novedad_ausentismo n
                  JOIN empleados.empleado e ON e.id = n.empleado_id
                  LEFT JOIN empleados.cargo c ON c.id = e.cargo_id
                 WHERE n.estado = 'APROBADA' AND n.periodo && daterange(?, ?, '[]')
                """ + filtroCargo + """
                 GROUP BY n.tipo
                 ORDER BY dias DESC
                """), (rs, i) -> new CausaDeAusentismo(rs.getString("tipo"), rs.getBigDecimal("dias"),
                        rs.getLong("cantidad")), desde, hasta, cargoId, cargoId, area, area);

        return new ResumenDeIndicadores(diasPerdidos, ausentesHoy, incapacidadesActivas, ausenciasInjustificadas,
                causas);
    }

    @Override
    @Transactional(readOnly = true)
    public List<FilaDeCaracterizacion> caracterizacionDeAusentismo(int anio) {
        LocalDate inicioDelAnio = LocalDate.of(anio, 1, 1);
        LocalDate finDelAnio = LocalDate.of(anio, 12, 31);
        return jdbc.query("""
                SELECT (e.nombres || ' ' || e.apellidos) AS nombre_empleado, e.identidad_numero AS cedula,
                       car.nombre AS cargo, car.area_dependencia AS area,
                       n.tipo, n.fecha_inicio, n.fecha_fin, n.dias_habiles, n.dias_totales, n.remunerada, n.motivo,
                       CASE WHEN n.codigo_enfermedad IS NULL THEN NULL
                            ELSE pgp_sym_decrypt(n.codigo_enfermedad, ?::text) END AS codigo_enfermedad,
                       n.entidad_expedidora, e.salario_base
                  FROM novedades.novedad_ausentismo n
                  JOIN empleados.empleado e ON e.id = n.empleado_id
                  LEFT JOIN empleados.cargo car ON car.id = e.cargo_id
                 WHERE n.estado = 'APROBADA' AND n.periodo && daterange(?, ?, '[]')
                 ORDER BY n.fecha_inicio
                """, (rs, i) -> new FilaDeCaracterizacion(
                        rs.getString("nombre_empleado"), rs.getString("cedula"), rs.getString("cargo"),
                        rs.getString("area"), TipoDeNovedad.valueOf(rs.getString("tipo")),
                        fecha(rs, "fecha_inicio"), fecha(rs, "fecha_fin"), rs.getBigDecimal("dias_habiles"),
                        rs.getBigDecimal("dias_totales"), rs.getBoolean("remunerada"), rs.getString("motivo"),
                        rs.getString("codigo_enfermedad"), rs.getString("entidad_expedidora"),
                        rs.getBigDecimal("salario_base")),
                claveDeCifrado, inicioDelAnio, finDelAnio);
    }

    @Override
    @Transactional(readOnly = true)
    public Map<YearMonth, Long> empleadosActivosPorMes(int anio) {
        LocalDate inicioDelAnio = LocalDate.of(anio, 1, 1);
        return jdbc.query("""
                SELECT m.mes::date AS mes, count(DISTINCT p.empleado_id) AS activos
                  FROM generate_series(?::date, ?::date + interval '11 months', interval '1 month') AS m(mes)
                  LEFT JOIN empleados.periodo_laboral p
                    ON p.fecha_inicio <= (m.mes + interval '1 month' - interval '1 day')::date
                   AND (p.fecha_retiro IS NULL OR p.fecha_retiro >= m.mes::date)
                 GROUP BY m.mes
                 ORDER BY m.mes
                """, rs -> {
            Map<YearMonth, Long> resultado = new java.util.LinkedHashMap<>();
            while (rs.next()) {
                resultado.put(YearMonth.from(rs.getDate("mes").toLocalDate()), rs.getLong("activos"));
            }
            return resultado;
        }, inicioDelAnio, inicioDelAnio);
    }

    @Override
    @Transactional(readOnly = true)
    public Map<Long, Long> diasCubiertosPorEmpleado(YearMonth mes) {
        LocalDate inicioDelMes = mes.atDay(1);
        LocalDate finDelMes = mes.atEndOfMonth();
        return jdbc.query("""
                SELECT empleado_id,
                       sum(upper(periodo * daterange(?, ?, '[]')) - lower(periodo * daterange(?, ?, '[]'))) AS dias
                  FROM novedades.novedad_ausentismo
                 WHERE estado = 'APROBADA' AND periodo && daterange(?, ?, '[]')
                 GROUP BY empleado_id
                """, rs -> {
            Map<Long, Long> resultado = new java.util.HashMap<>();
            while (rs.next()) {
                resultado.put(rs.getLong("empleado_id"), rs.getLong("dias"));
            }
            return resultado;
        }, inicioDelMes, finDelMes, inicioDelMes, finDelMes, inicioDelMes, finDelMes);
    }

    private static final RowMapper<NovedadDeAusentismo> MAPEADOR = (ResultSet rs, int i) -> aDominio(rs);

    private static NovedadDeAusentismo aDominio(ResultSet rs) throws SQLException {
        BigDecimal diasHabiles = rs.getBigDecimal("dias_habiles");
        BigDecimal diasTotales = rs.getBigDecimal("dias_totales");
        return NovedadDeAusentismo.rehidratar(
                NovedadId.de(rs.getLong("id")),
                EmpleadoId.de(rs.getLong("empleado_id")),
                PeriodoLaboralId.de(rs.getLong("periodo_laboral_id")),
                TipoDeNovedad.valueOf(rs.getString("tipo")),
                fecha(rs, "fecha_inicio"),
                fecha(rs, "fecha_fin"),
                diasHabiles,
                diasTotales,
                rs.getString("motivo"),
                rs.getBoolean("remunerada"),
                rs.getString("codigo_enfermedad"),
                rs.getString("entidad_expedidora"),
                EstadoDeNovedad.valueOf(rs.getString("estado")),
                OrigenDeNovedad.valueOf(rs.getString("origen")),
                rs.getString("motivo_resolucion"),
                rs.getTimestamp("creada_en").toInstant());
    }

    private static LocalDate fecha(ResultSet rs, String columna) throws SQLException {
        java.sql.Date d = rs.getDate(columna);
        return d == null ? null : d.toLocalDate();
    }
}
