package co.recuca.arranque.persistencia;

import co.recuca.compartido.dominio.EmpleadoId;
import co.recuca.empleados.aplicacion.puerto.ConsultaDeEmpleados;
import co.recuca.empleados.dominio.CargoId;
import co.recuca.empleados.dominio.ElementoId;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.sql.Date;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/**
 * El listado de CU-016 y los derivados de la ficha, resueltos en la base.
 *
 * <h2>Por qué una sola consulta con condiciones neutralizables</h2>
 *
 * <p>Los cuatro filtros de RF-EMP-06 son combinables (CU-016 criterio 4), lo que
 * da dieciséis combinaciones. Concatenar el {@code WHERE} según cuáles vengan
 * produciría dieciséis sentencias distintas —PostgreSQL no reutilizaría el plan y
 * el registro de sentencias lentas se llenaría de variantes de la misma
 * consulta—, y sobre todo abriría la puerta a construirlo por concatenación de
 * texto, que es como se escribe una inyección SQL sin querer.</p>
 *
 * <p>Aquí la sentencia es <b>siempre la misma</b> y cada filtro se neutraliza con
 * {@code (:parametro IS NULL OR columna = :parametro)}. Un filtro ausente llega
 * como nulo y la condición se cumple sola.</p>
 *
 * <h2>Los CAST no son adorno</h2>
 *
 * <p>Con un parámetro nulo, PostgreSQL no puede deducir su tipo y falla con
 * «could not determine data type of parameter». El {@code CAST} se lo dice. Y en
 * el caso de la cédula hay una segunda razón: la columna es {@code citext}, de
 * modo que comparar contra {@code text} sin convertir haría que «ABC123» y
 * «abc123» fueran documentos distintos, justo lo que RN-01 impide.</p>
 *
 * <h2>El periodo relevante</h2>
 *
 * <p>Un empleado activo tiene un periodo vigente; uno retirado no tiene ninguno.
 * Si la consulta uniera solo con el vigente, la fila de un retirado saldría sin
 * fecha de ingreso y la consulta histórica de CU-018 no podría decir cuándo
 * estuvo vinculado. El {@code LATERAL} elige el vigente si existe y, si no, el
 * último cerrado.</p>
 */
@Repository
@Transactional(readOnly = true)
public class ConsultaDeEmpleadosJdbc implements ConsultaDeEmpleados {

    /**
     * El vínculo del que cuelga la fila: el vigente, o el último cerrado.
     *
     * <p>{@code ORDER BY (estado = 'VIGENTE') DESC} y no un {@code WHERE}: hay que
     * preferir el vigente sin excluir a quien no lo tiene.</p>
     */
    private static final String PERIODO_RELEVANTE = """
            LEFT JOIN LATERAL (
                SELECT p.id, p.fecha_inicio, p.fecha_retiro, p.motivo_retiro, p.estado
                  FROM empleados.periodo_laboral p
                 WHERE p.empleado_id = e.id
                 ORDER BY (p.estado = 'VIGENTE') DESC, p.numero_vinculo DESC
                 LIMIT 1) pl ON true
            """;

    /**
     * El contrato vigente del vínculo, del que sale el tipo de contrato (RN-21).
     *
     * <p>{@code LATERAL ... LIMIT 1} y no un {@code LEFT JOIN} directo:
     * {@code ex_contrato_sin_traslape} impide que dos contratos vigentes del mismo
     * periodo <b>se solapen</b>, no que existan dos consecutivos. Con un join
     * simple, ese empleado aparecería dos veces en el listado y el total de la
     * paginación mentiría.</p>
     */
    private static final String CONTRATO_VIGENTE = """
            LEFT JOIN LATERAL (
                SELECT ct.tipo
                  FROM contratos.contrato ct
                 WHERE ct.periodo_laboral_id = pl.id AND ct.estado = 'VIGENTE'
                   AND pl.estado = 'VIGENTE'
                 ORDER BY ct.fecha_inicio DESC
                 LIMIT 1) cv ON true
            """;

    /**
     * Visible en el paquete y no privado: lo reutiliza
     * {@link PerfilSociodemograficoJdbc} (CU-019).
     *
     * <p>CU-019 paso 2 ofrece exportar «un subconjunto según los filtros vigentes
     * de CU-016», de modo que los dos tienen que filtrar <b>igual</b>. Copiar el
     * origen y las condiciones habría hecho que RN-04 —la primera línea de
     * {@code CONDICIONES}— viviera en dos sitios, y que el día que se añada un
     * filtro la exportación devolviera un conjunto distinto del que el
     * administrador tiene en pantalla.</p>
     */
    static final String ORIGEN = """
              FROM empleados.empleado e
              JOIN empleados.cargo c ON c.id = e.cargo_id
              JOIN empleados.elemento_catalogo t ON t.id = e.turno_elemento_id
            """ + PERIODO_RELEVANTE + CONTRATO_VIGENTE;

    /**
     * Las condiciones. La primera es RN-04 en una línea: sin consulta histórica
     * explícita, los retirados no aparecen.
     */
    static final String CONDICIONES = """
             WHERE (:incluirRetirados OR e.estado = 'ACTIVO')
               AND (CAST(:busqueda AS text) IS NULL
                    OR e.identidad_numero = CAST(:busqueda AS citext)
                    OR (e.apellidos || ' ' || e.nombres) ILIKE CAST(:patron AS text)
                    OR (e.nombres || ' ' || e.apellidos) ILIKE CAST(:patron AS text))
               AND (CAST(:cargo AS bigint) IS NULL OR e.cargo_id = CAST(:cargo AS bigint))
               AND (CAST(:area AS text) IS NULL OR c.area_dependencia = CAST(:area AS text))
               AND (CAST(:turno AS bigint) IS NULL
                    OR e.turno_elemento_id = CAST(:turno AS bigint))
               AND (CAST(:tipoContrato AS text) IS NULL OR cv.tipo = CAST(:tipoContrato AS text))
            """;

    private final NamedParameterJdbcTemplate jdbc;

    public ConsultaDeEmpleadosJdbc(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public Pagina<FilaDeEmpleado> buscar(Criterios criterios) {
        MapSqlParameterSource p = parametros(criterios);

        Long total = jdbc.queryForObject("SELECT count(*)" + ORIGEN + CONDICIONES, p, Long.class);
        long cuantos = total == null ? 0L : total;
        if (cuantos == 0) {
            // CU-016 FE-01. Se devuelve la página vacía y no se lanza nada: «sin
            // resultados» es un desenlace normal de una búsqueda, no un error.
            return new Pagina<>(List.of(), 0, criterios.pagina(), criterios.tamano());
        }

        List<FilaDeEmpleado> filas = jdbc.query("""
                SELECT e.id, e.identidad_tipo, e.identidad_numero::text AS identidad_numero,
                       e.nombres, e.apellidos, c.nombre::text AS cargo, c.area_dependencia,
                       t.nombre::text AS turno, cv.tipo AS tipo_contrato_vigente, e.estado,
                       pl.fecha_inicio AS fecha_ingreso, pl.fecha_retiro, pl.motivo_retiro
                """ + ORIGEN + CONDICIONES + """
                 ORDER BY e.apellidos, e.nombres, e.id
                 LIMIT :tamano OFFSET :desplazamiento
                """, p, ConsultaDeEmpleadosJdbc::aFila);

        return new Pagina<>(filas, cuantos, criterios.pagina(), criterios.tamano());
    }

    @Override
    public Optional<Derivados> derivadosDe(EmpleadoId empleadoId) {
        // Desde la vista y no reconstruyéndolo aquí: reportes.v_ficha_empleado es
        // el único lugar donde vive la derivación de RN-21, y que la ficha y los
        // reportes lean de ahí es lo que garantiza que digan lo mismo.
        return jdbc.query("""
                SELECT cargo, area_dependencia, edad, fecha_ingreso, tipo_contrato_vigente
                  FROM reportes.v_ficha_empleado WHERE empleado_id = :id
                """,
                new MapSqlParameterSource("id", empleadoId.valor()),
                (rs, n) -> new Derivados(
                        rs.getString("cargo"),
                        rs.getString("area_dependencia"),
                        (Integer) rs.getObject("edad"),
                        fecha(rs, "fecha_ingreso"),
                        rs.getString("tipo_contrato_vigente")))
                .stream().findFirst();
    }

    @Override
    public List<String> areas() {
        // Del cargo, que es donde vive el área (RN-21, DEC-021). Tomarlas de los
        // empleados dejaría fuera las de los cargos sin nadie asignado, y el
        // filtro no ofrecería un área recién creada hasta que alguien la ocupara.
        return jdbc.getJdbcTemplate().queryForList(
                "SELECT DISTINCT area_dependencia FROM empleados.cargo ORDER BY 1", String.class);
    }

    static MapSqlParameterSource parametros(Criterios c) {
        String busqueda = c.busqueda();
        return new MapSqlParameterSource()
                .addValue("incluirRetirados", c.incluirRetirados())
                .addValue("busqueda", busqueda)
                // El patrón se arma aquí y no en el SQL para que los comodines no
                // se concatenen dentro de la sentencia. Se escapan los que el
                // usuario escriba: sin esto, buscar «%» devolvería a todo el mundo.
                .addValue("patron", busqueda == null ? null : "%" + escapar(busqueda) + "%")
                .addValue("cargo", Optional.ofNullable(c.cargo()).map(CargoId::valor).orElse(null))
                .addValue("area", c.area())
                .addValue("turno", Optional.ofNullable(c.turno()).map(ElementoId::valor).orElse(null))
                .addValue("tipoContrato", c.tipoDeContrato())
                .addValue("tamano", c.tamano())
                .addValue("desplazamiento", (long) c.pagina() * c.tamano());
    }

    /** Neutraliza los comodines de {@code LIKE} que el usuario haya escrito. */
    private static String escapar(String texto) {
        return texto.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }

    private static FilaDeEmpleado aFila(ResultSet rs, int fila) throws SQLException {
        return new FilaDeEmpleado(
                rs.getLong("id"),
                rs.getString("identidad_tipo"),
                rs.getString("identidad_numero"),
                rs.getString("nombres"),
                rs.getString("apellidos"),
                rs.getString("cargo"),
                rs.getString("area_dependencia"),
                rs.getString("turno"),
                rs.getString("tipo_contrato_vigente"),
                rs.getString("estado"),
                fecha(rs, "fecha_ingreso"),
                fecha(rs, "fecha_retiro"),
                rs.getString("motivo_retiro"));
    }

    private static LocalDate fecha(ResultSet rs, String columna) throws SQLException {
        Date d = rs.getDate(columna);
        return d == null ? null : d.toLocalDate();
    }
}
