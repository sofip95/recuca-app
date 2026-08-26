package co.recuca.arranque.persistencia;

import co.recuca.compartido.dominio.CuentaAccesoId;
import co.recuca.compartido.dominio.EmpleadoId;
import co.recuca.seguridad.aplicacion.puerto.ConsultaDeBitacora;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Lectura de la bitácora (CU-005).
 *
 * <p>JDBC y no JPA, por lo mismo que la escritura: la tabla está particionada,
 * tiene clave primaria compuesta y aquí solo se lee. Una entidad JPA no aportaría
 * nada y obligaría a modelar una clave embebida.</p>
 *
 * <p><b>Todos los filtros van como parámetros vinculados</b>, nunca concatenados
 * en el SQL. Es una consulta con filtros opcionales que vienen de la interfaz,
 * es decir, el escenario clásico de inyección de SQL (OWASP A03); el patrón de
 * ir componiendo la cláusula {@code WHERE} con literales sería aquí
 * especialmente peligroso porque esta tabla es el registro que prueba lo que
 * ocurrió en el sistema.</p>
 */
@Repository
@Transactional(readOnly = true)
public class ConsultaDeBitacoraJdbc implements ConsultaDeBitacora {

    private static final String COLUMNAS = """
            id, ocurrido_en, cuenta_acceso_id, rol_actor, con_cuenta_respaldo, accion,
            entidad_tipo, entidad_id, empleado_id, resultado, motivo, origen_cambio,
            host(direccion_origen) AS direccion_origen,
            valor_anterior::text AS valor_anterior, valor_nuevo::text AS valor_nuevo,
            periodo_laboral_id
            """;

    /**
     * Un solo lector de filas para las dos consultas.
     *
     * <p>Estaba duplicado, y con dieciséis columnas la duplicación dejó de ser
     * inocente: el detalle de CU-005 y el listado tienen que devolver lo mismo, y
     * dos copias divergen en la primera columna que se añada a una sola.</p>
     */
    private static final RowMapper<Asiento> LECTOR = (rs, n) -> new Asiento(
            rs.getLong("id"),
            rs.getTimestamp("ocurrido_en").toInstant(),
            (Long) rs.getObject("cuenta_acceso_id"),
            rs.getString("rol_actor"),
            rs.getBoolean("con_cuenta_respaldo"),
            rs.getString("accion"),
            rs.getString("entidad_tipo"),
            (Long) rs.getObject("entidad_id"),
            (Long) rs.getObject("empleado_id"),
            rs.getString("resultado"),
            rs.getString("motivo"),
            rs.getString("origen_cambio"),
            rs.getString("direccion_origen"),
            rs.getString("valor_anterior"),
            rs.getString("valor_nuevo"),
            (Long) rs.getObject("periodo_laboral_id"));

    private final JdbcTemplate jdbc;

    public ConsultaDeBitacoraJdbc(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public Pagina buscar(Filtro filtro) {
        // El rango es opcional en el SQL —no en el caso de uso—: CU-015 consulta el
        // historial completo de UN empleado, y ahí el tope de un año no aplica
        // (DEC-100). Quien decide si puede faltar es ConsultarBitacora, no esto.
        StringBuilder donde = new StringBuilder(" WHERE true ");
        List<Object> args = new ArrayList<>();
        if (filtro.desde() != null) {
            donde.append(" AND ocurrido_en >= ? ");
            args.add(Timestamp.from(filtro.desde()));
        }
        if (filtro.hasta() != null) {
            donde.append(" AND ocurrido_en < ? ");
            args.add(Timestamp.from(filtro.hasta()));
        }

        if (filtro.cuentaAccesoId() != null) {
            donde.append(" AND cuenta_acceso_id = ? ");
            args.add(filtro.cuentaAccesoId().valor());
        }
        if (filtro.empleadoId() != null) {
            donde.append(" AND empleado_id = ? ");
            args.add(filtro.empleadoId().valor());
        }
        if (filtro.accion() != null && !filtro.accion().isBlank()) {
            donde.append(" AND accion = ? ");
            args.add(filtro.accion());
        }
        if (filtro.entidadTipo() != null && !filtro.entidadTipo().isBlank()) {
            donde.append(" AND entidad_tipo = ? ");
            args.add(filtro.entidadTipo());
        }

        Long total = jdbc.queryForObject(
                "SELECT count(*) FROM compartido.registro_auditoria" + donde, Long.class, args.toArray());

        List<Object> argsPagina = new ArrayList<>(args);
        argsPagina.add(filtro.tamanoPagina());
        argsPagina.add(filtro.pagina() * filtro.tamanoPagina());

        List<Asiento> asientos = jdbc.query(
                "SELECT " + COLUMNAS + " FROM compartido.registro_auditoria" + donde
                        + " ORDER BY ocurrido_en DESC, id DESC LIMIT ? OFFSET ?",
                LECTOR, argsPagina.toArray());

        return new Pagina(asientos, total == null ? 0 : total, filtro.pagina(), filtro.tamanoPagina());
    }

    @Override
    public Optional<Asiento> porId(long id, java.time.Instant ocurridoEn) {
        // Se pide también el instante porque la clave primaria es compuesta
        // (id, ocurrido_en): con él, PostgreSQL va directo a la partición
        // correspondiente en vez de recorrerlas todas.
        return jdbc.query("SELECT " + COLUMNAS
                        + " FROM compartido.registro_auditoria WHERE id = ? AND ocurrido_en = ?",
                LECTOR, id, Timestamp.from(ocurridoEn)).stream().findFirst();
    }
}
