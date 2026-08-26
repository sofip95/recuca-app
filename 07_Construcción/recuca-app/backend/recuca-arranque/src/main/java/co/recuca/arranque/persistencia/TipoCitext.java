package co.recuca.arranque.persistencia;

import org.hibernate.type.SqlTypes;
import org.hibernate.type.descriptor.jdbc.VarcharJdbcType;

import java.sql.Types;

/**
 * Tipo JDBC para las columnas {@code citext} de PostgreSQL.
 *
 * <p>Resuelve un choque concreto entre dos verdades. El controlador JDBC reporta
 * {@code citext} como {@code Types.OTHER}, de modo que la validación de esquema
 * de Hibernate rechaza el mapeo normal a {@code varchar}. Pero declarar la
 * columna como {@code OTHER} sin más hace que el valor se envíe como
 * {@code bytea}, y la consulta falla con «operator does not exist: citext =
 * bytea» —un error desconcertante, porque el mapeo parece correcto—.</p>
 *
 * <p>La salida es separar las dos preguntas: <b>cómo se enlaza el valor</b> —como
 * cadena, heredado de {@link VarcharJdbcType}— y <b>qué tipo declara ser</b>
 * —{@code OTHER}, que es lo que la base reporta—. Con eso la validación compara
 * lo mismo que hay y el enlace sigue enviando texto, que {@code citext} acepta
 * por conversión implícita.</p>
 */
public class TipoCitext extends VarcharJdbcType {

    public static final TipoCitext INSTANCIA = new TipoCitext();

    @Override
    public int getJdbcTypeCode() {
        return Types.OTHER;      // lo que PostgreSQL informa para citext
    }

    @Override
    public int getDdlTypeCode() {
        return SqlTypes.VARCHAR; // el esquema lo gobierna Flyway; esto solo evita sorpresas
    }

    @Override
    public String toString() {
        return "TipoCitext";
    }
}
