package co.recuca.arranque.persistencia;

import co.recuca.empleados.aplicacion.puerto.ConsultaDeEmpleados.Criterios;
import co.recuca.empleados.aplicacion.puerto.PerfilSociodemografico;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;

/**
 * La consulta que alimenta el archivo de CU-019 (RF-EMP-09).
 *
 * <h2>Reutiliza el origen y las condiciones de CU-016</h2>
 *
 * <p>Y no por ahorrar líneas: el paso 2 de CU-019 ofrece exportar «un subconjunto
 * según los filtros vigentes de CU-016». Si el filtrado estuviera escrito dos
 * veces, el archivo y la pantalla podrían discrepar —y discreparían el día que se
 * añadiera un filtro a una sola—, de modo que el administrador exportaría un
 * conjunto distinto del que está viendo sin que nada se lo advirtiera.</p>
 *
 * <h2>Los ocho catálogos se resuelven aquí, en un solo viaje</h2>
 *
 * <p>Género, etnia, discapacidad, estado civil, tipo de vivienda, medio de
 * transporte, nivel de escolaridad y nivel de Sisbén son referencias a
 * {@code elemento_catalogo}. Se unen con {@code LEFT JOIN} —no con {@code JOIN}—
 * porque tres de ellos son opcionales en la ficha: con una unión interna, un
 * empleado sin nivel de Sisbén desaparecería del archivo entero por un campo
 * vacío, y el informe contaría de menos sin decirlo.</p>
 *
 * <h2>El descifrado ocurre en la sentencia</h2>
 *
 * <p>{@code habitos_vida_salud} es {@code bytea} cifrado con pgcrypto, cuyas
 * funciones solo pueden invocarse dentro de SQL (DEC-087). Es la misma clave y el
 * mismo mecanismo que usa {@link EmpleadoAdaptador} para leer la ficha.</p>
 *
 * <h2>Sin paginar, y sin tope</h2>
 *
 * <p>Los criterios traen página y tamaño porque son los de CU-016; aquí se
 * ignoran. La consulta devuelve el alcance completo, que es lo que una
 * exportación significa. Lo que evita el abuso no es un límite de filas sino que
 * la operación esté declarada, restringida al administrador y auditada.</p>
 */
@Repository
@Transactional(readOnly = true)
public class PerfilSociodemograficoJdbc implements PerfilSociodemografico {

    private static final String CATALOGOS = """
            LEFT JOIN empleados.elemento_catalogo gen ON gen.id = e.genero_elemento_id
            LEFT JOIN empleados.elemento_catalogo etn ON etn.id = e.etnia_elemento_id
            LEFT JOIN empleados.elemento_catalogo dis ON dis.id = e.discapacidad_elemento_id
            LEFT JOIN empleados.elemento_catalogo eci ON eci.id = e.estado_civil_elemento_id
            LEFT JOIN empleados.elemento_catalogo viv ON viv.id = e.tipo_vivienda_elemento_id
            LEFT JOIN empleados.elemento_catalogo tra ON tra.id = e.medio_transporte_elemento_id
            LEFT JOIN empleados.elemento_catalogo esc ON esc.id = e.nivel_escolaridad_elemento_id
            LEFT JOIN empleados.elemento_catalogo sis ON sis.id = e.nivel_sisben_elemento_id
            LEFT JOIN reportes.v_ficha_empleado vf ON vf.empleado_id = e.id
            """;

    private static final String COLUMNAS = """
            SELECT e.identidad_tipo, e.identidad_numero::text AS identidad_numero,
                   e.nombres, e.apellidos, e.estado,
                   vf.edad,
                   gen.nombre AS genero, etn.nombre AS etnia, dis.nombre AS discapacidad,
                   eci.nombre AS estado_civil, viv.nombre AS tipo_vivienda,
                   tra.nombre AS medio_transporte, esc.nombre AS nivel_escolaridad,
                   sis.nombre AS nivel_sisben,
                   e.ciudad_residencia, e.personas_a_cargo, e.es_cabeza_de_familia,
                   e.profesion, e.ingresos_adicionales,
                   CASE WHEN e.habitos_vida_salud IS NULL THEN NULL
                        ELSE pgp_sym_decrypt(e.habitos_vida_salud, CAST(:clave AS text))
                   END AS habitos_vida_salud,
                   e.desplazamiento_casa_trabajo, e.hobby,
                   c.nombre AS cargo, c.area_dependencia
            """;

    private final NamedParameterJdbcTemplate jdbc;
    private final String claveDeCifrado;

    public PerfilSociodemograficoJdbc(
            NamedParameterJdbcTemplate jdbc,
            @Value("${recuca.cifrado.clave-datos-sensibles}") String claveDeCifrado) {
        this.jdbc = jdbc;
        this.claveDeCifrado = claveDeCifrado;
    }

    @Override
    public List<Fila> exportar(Criterios criterios) {
        MapSqlParameterSource p = ConsultaDeEmpleadosJdbc.parametros(criterios)
                .addValue("clave", claveDeCifrado);

        return jdbc.query(COLUMNAS + ConsultaDeEmpleadosJdbc.ORIGEN + CATALOGOS
                        + ConsultaDeEmpleadosJdbc.CONDICIONES
                        + " ORDER BY e.apellidos, e.nombres ",
                p, PerfilSociodemograficoJdbc::aFila);
    }

    private static Fila aFila(ResultSet rs, int n) throws SQLException {
        return new Fila(
                rs.getString("identidad_tipo"),
                rs.getString("identidad_numero"),
                rs.getString("nombres"),
                rs.getString("apellidos"),
                // La vista la declara smallint: getObject devolvería un Short y el
                // reparto a Integer fallaría en tiempo de ejecución, no al compilar.
                rs.getObject("edad") == null ? null : rs.getInt("edad"),
                rs.getString("genero"),
                rs.getString("etnia"),
                rs.getString("discapacidad"),
                rs.getString("estado_civil"),
                rs.getString("ciudad_residencia"),
                rs.getString("tipo_vivienda"),
                rs.getString("medio_transporte"),
                rs.getString("nivel_escolaridad"),
                rs.getString("nivel_sisben"),
                rs.getObject("personas_a_cargo") == null ? null : rs.getInt("personas_a_cargo"),
                (Boolean) rs.getObject("es_cabeza_de_familia"),
                rs.getString("profesion"),
                rs.getBigDecimal("ingresos_adicionales"),
                rs.getString("habitos_vida_salud"),
                rs.getString("desplazamiento_casa_trabajo"),
                rs.getString("hobby"),
                rs.getString("cargo"),
                rs.getString("area_dependencia"),
                rs.getString("estado"));
    }
}
