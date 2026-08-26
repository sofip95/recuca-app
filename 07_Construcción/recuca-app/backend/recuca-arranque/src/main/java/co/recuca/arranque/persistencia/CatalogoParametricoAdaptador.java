package co.recuca.arranque.persistencia;

import co.recuca.compartido.dominio.RecursoNoEncontrado;
import co.recuca.empleados.aplicacion.puerto.CatalogoParametricoRepositorio;
import co.recuca.empleados.dominio.CodigoDeCatalogo;
import co.recuca.empleados.dominio.ElementoDeCatalogo;
import co.recuca.empleados.dominio.ElementoId;
import co.recuca.empleados.dominio.EstadoDeCatalogo;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
@Transactional
public class CatalogoParametricoAdaptador implements CatalogoParametricoRepositorio {

    private final ElementoCatalogoJpa jpa;
    private final JdbcTemplate jdbc;

    public CatalogoParametricoAdaptador(ElementoCatalogoJpa jpa, JdbcTemplate jdbc) {
        this.jpa = jpa;
        this.jdbc = jdbc;
    }

    /**
     * CU-132 paso 2.
     *
     * <p>Devuelve los <b>diez</b> catálogos de la tabla: los nueve de CU-132 más
     * {@code ESTADO_CAMBIO_SGSST}, que M10 añadió sobre el mismo mecanismo
     * (DEC-040). Filtrar aquí los que no son de CU-132 escondería un catálogo
     * administrable de la única pantalla que lo administra.</p>
     *
     * <p>TURNO aparecerá con cero valores activos hasta que el administrador cree
     * el primero: se entrega vacío a propósito (DEC-074).</p>
     */
    @Override
    @Transactional(readOnly = true)
    public List<ResumenDeCatalogo> listarCatalogos() {
        return jdbc.query("""
                SELECT c.codigo, c.nombre, c.es_clasificacion_oficial, c.fuente_oficial,
                       (SELECT count(*) FROM empleados.elemento_catalogo e
                         WHERE e.catalogo_parametrico_id = c.id AND e.estado = 'ACTIVO') AS activos
                  FROM empleados.catalogo_parametrico c
                 ORDER BY c.nombre
                """,
                (rs, fila) -> new ResumenDeCatalogo(
                        rs.getString("codigo"),
                        rs.getString("nombre"),
                        rs.getBoolean("es_clasificacion_oficial"),
                        rs.getString("fuente_oficial"),
                        rs.getLong("activos")));
    }

    /**
     * CU-132 paso 4 · los valores de un catálogo con cuántos empleados los tienen.
     *
     * <p>El conteo cruza las <b>nueve</b> columnas de selección de {@code empleado},
     * una por catálogo, porque la ficha referencia cada uno con su propia clave
     * foránea. Se resuelve con una sola pasada en lugar de con nueve consultas.</p>
     *
     * <p><b>Las nueve, no ocho.</b> {@code nivel_sisben_elemento_id} es la única
     * que admite nulos y por eso es la que se olvida; olvidarla haría que todos
     * los valores de NIVEL_SISBEN aparecieran con «0 empleados asignados», y ese
     * cero se combina de la peor manera con FE-04: el administrador vería que
     * nadie usa «Grupo B», lo desactivaría, y el dato en el que se apoyó para
     * decidir sería falso.</p>
     */
    @Override
    @Transactional(readOnly = true)
    public List<ResumenDeElemento> listarElementos(CodigoDeCatalogo catalogo) {
        return jdbc.query("""
                SELECT e.id, e.nombre::text AS nombre, e.orden, e.es_valor_oficial, e.estado,
                       (SELECT count(*) FROM empleados.empleado x
                         WHERE x.turno_elemento_id             = e.id
                            OR x.genero_elemento_id            = e.id
                            OR x.etnia_elemento_id             = e.id
                            OR x.discapacidad_elemento_id      = e.id
                            OR x.estado_civil_elemento_id      = e.id
                            OR x.tipo_vivienda_elemento_id     = e.id
                            OR x.medio_transporte_elemento_id  = e.id
                            OR x.nivel_escolaridad_elemento_id = e.id
                            OR x.nivel_sisben_elemento_id      = e.id) AS asignados
                  FROM empleados.elemento_catalogo e
                  JOIN empleados.catalogo_parametrico c ON c.id = e.catalogo_parametrico_id
                 WHERE c.codigo = ?
                 ORDER BY e.orden, e.nombre
                """,
                (rs, fila) -> new ResumenDeElemento(
                        ElementoId.de(rs.getLong("id")),
                        rs.getString("nombre"),
                        rs.getInt("orden"),
                        rs.getBoolean("es_valor_oficial"),
                        rs.getString("estado"),
                        rs.getLong("asignados")),
                catalogo.valor());
    }

    @Override
    @Transactional(readOnly = true)
    public List<ElementoDeCatalogo> activosDe(CodigoDeCatalogo catalogo) {
        return jdbc.query("""
                SELECT e.id, e.nombre::text AS nombre, e.orden, e.es_valor_oficial, e.estado
                  FROM empleados.elemento_catalogo e
                  JOIN empleados.catalogo_parametrico c ON c.id = e.catalogo_parametrico_id
                 WHERE c.codigo = ? AND e.estado = 'ACTIVO'
                 ORDER BY e.orden, e.nombre
                """,
                (rs, fila) -> ElementoDeCatalogo.rehidratar(
                        ElementoId.de(rs.getLong("id")), catalogo,
                        rs.getString("nombre"), rs.getInt("orden"),
                        rs.getBoolean("es_valor_oficial"),
                        EstadoDeCatalogo.valueOf(rs.getString("estado"))),
                catalogo.valor());
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<ElementoDeCatalogo> porId(ElementoId id) {
        List<ElementoDeCatalogo> encontrados = jdbc.query("""
                SELECT e.id, e.nombre::text AS nombre, e.orden, e.es_valor_oficial, e.estado,
                       c.codigo
                  FROM empleados.elemento_catalogo e
                  JOIN empleados.catalogo_parametrico c ON c.id = e.catalogo_parametrico_id
                 WHERE e.id = ?
                """,
                (rs, fila) -> ElementoDeCatalogo.rehidratar(
                        ElementoId.de(rs.getLong("id")),
                        CodigoDeCatalogo.de(rs.getString("codigo")),
                        rs.getString("nombre"), rs.getInt("orden"),
                        rs.getBoolean("es_valor_oficial"),
                        EstadoDeCatalogo.valueOf(rs.getString("estado"))),
                id.valor());
        return encontrados.stream().findFirst();
    }

    /**
     * Varios valores de una vez (CU-007 paso 4).
     *
     * <p>Se resuelve con {@code = ANY(?)} sobre un arreglo y no con un {@code IN}
     * de tamaño variable: un {@code IN} construido por concatenación produce una
     * sentencia distinta por cada número de identificadores, de modo que
     * PostgreSQL no reutiliza el plan y el registro de sentencias lentas se llena
     * de variantes de la misma consulta. Con el arreglo, la sentencia es siempre
     * la misma y el parámetro sigue siendo un parámetro.</p>
     */
    @Override
    @Transactional(readOnly = true)
    public List<ElementoDeCatalogo> porIds(Collection<ElementoId> ids) {
        if (ids == null || ids.isEmpty()) {
            return List.of();
        }
        Long[] valores = ids.stream().map(ElementoId::valor).distinct().toArray(Long[]::new);
        return jdbc.query("""
                SELECT e.id, e.nombre::text AS nombre, e.orden, e.es_valor_oficial, e.estado,
                       c.codigo
                  FROM empleados.elemento_catalogo e
                  JOIN empleados.catalogo_parametrico c ON c.id = e.catalogo_parametrico_id
                 WHERE e.id = ANY (?)
                """,
                ps -> ps.setArray(1, ps.getConnection().createArrayOf("bigint", valores)),
                (rs, fila) -> ElementoDeCatalogo.rehidratar(
                        ElementoId.de(rs.getLong("id")),
                        CodigoDeCatalogo.de(rs.getString("codigo")),
                        rs.getString("nombre"), rs.getInt("orden"),
                        rs.getBoolean("es_valor_oficial"),
                        EstadoDeCatalogo.valueOf(rs.getString("estado"))));
    }

    @Override
    public ElementoDeCatalogo guardar(ElementoDeCatalogo elemento) {
        ElementoCatalogoEntidad e = elemento.id()
                .flatMap(id -> jpa.findById(id.valor()))
                .orElseGet(ElementoCatalogoEntidad::new);
        if (e.getCatalogoParametricoId() == null) {
            e.setCatalogoParametricoId(idDelCatalogo(elemento.catalogo()));
        }
        e.setNombre(elemento.nombre());
        e.setOrden((short) elemento.orden());
        e.setEsValorOficial(elemento.esValorOficial());
        e.setEstado(elemento.estado().name());
        // saveAndFlush: sin el vaciado, uq_elemento_nombre saltaría al cerrar la
        // transacción y no dentro del manejador que traduce la restricción.
        ElementoCatalogoEntidad guardado = jpa.saveAndFlush(e);
        return ElementoDeCatalogo.rehidratar(
                ElementoId.de(guardado.getId()), elemento.catalogo(),
                guardado.getNombre(), guardado.getOrden(),
                guardado.isEsValorOficial(),
                EstadoDeCatalogo.valueOf(guardado.getEstado()));
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<ResumenDeCatalogo> porCodigo(CodigoDeCatalogo catalogo) {
        return jdbc.query("""
                SELECT c.codigo, c.nombre, c.es_clasificacion_oficial, c.fuente_oficial,
                       (SELECT count(*) FROM empleados.elemento_catalogo e
                         WHERE e.catalogo_parametrico_id = c.id AND e.estado = 'ACTIVO') AS activos
                  FROM empleados.catalogo_parametrico c
                 WHERE c.codigo = ?
                """,
                (rs, fila) -> new ResumenDeCatalogo(
                        rs.getString("codigo"),
                        rs.getString("nombre"),
                        rs.getBoolean("es_clasificacion_oficial"),
                        rs.getString("fuente_oficial"),
                        rs.getLong("activos")),
                catalogo.valor()).stream().findFirst();
    }

    private long idDelCatalogo(CodigoDeCatalogo catalogo) {
        List<Long> ids = jdbc.queryForList(
                "SELECT id FROM empleados.catalogo_parametrico WHERE codigo = ?",
                Long.class, catalogo.valor());
        return ids.stream().findFirst().orElseThrow(
                () -> new RecursoNoEncontrado("No existe el catálogo " + catalogo + "."));
    }
}
