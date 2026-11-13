package co.recuca.arranque.persistencia;

import co.recuca.compartido.dominio.EmpleadoId;
import co.recuca.contratos.aplicacion.puerto.DatosDelEmpleadoParaPlantilla;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.sql.Date;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Adaptador de {@link DatosDelEmpleadoParaPlantilla} (CU-034, DEC-202). SQL
 * directo de solo lectura sobre {@code empleados.empleado}, mismo criterio que
 * {@link CargoDelCatalogoAdaptador}: solo {@code recuca-arranque} puede
 * depender a la vez de M02 y M04.
 *
 * <p>Lee solo las columnas del catálogo de {@code CampoDePlantilla} con
 * origen {@code EMPLEADO}: nada médico, social ni de tallas. Cada valor sale
 * ya escrito como va en un contrato.</p>
 */
@Repository
@Transactional(readOnly = true)
public class DatosDelEmpleadoParaPlantillaJdbc implements DatosDelEmpleadoParaPlantilla {

    private static final String[] MESES = {"enero", "febrero", "marzo", "abril", "mayo", "junio", "julio",
            "agosto", "septiembre", "octubre", "noviembre", "diciembre"};

    private final JdbcTemplate jdbc;

    public DatosDelEmpleadoParaPlantillaJdbc(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public Map<String, String> valoresDe(EmpleadoId empleadoId) {
        List<Map<String, String>> filas = jdbc.query("""
                SELECT nombres, apellidos, identidad_tipo, identidad_numero::text AS identidad_numero,
                       identidad_fecha_expedicion, fecha_nacimiento, correo::text AS correo, celular,
                       ciudad_residencia, profesion, salario_base, eps, arl, fondo_pension, caja_compensacion
                  FROM empleados.empleado WHERE id = ?
                """, (rs, i) -> {
            Map<String, String> v = new HashMap<>();
            poner(v, "nombres", rs.getString("nombres"));
            poner(v, "apellidos", rs.getString("apellidos"));
            poner(v, "identidad_tipo", tipoDeDocumento(rs.getString("identidad_tipo")));
            poner(v, "identidad_numero", rs.getString("identidad_numero"));
            poner(v, "identidad_fecha_expedicion", fecha(rs.getDate("identidad_fecha_expedicion")));
            poner(v, "fecha_nacimiento", fecha(rs.getDate("fecha_nacimiento")));
            poner(v, "correo", rs.getString("correo"));
            poner(v, "celular", rs.getString("celular"));
            poner(v, "ciudad_residencia", rs.getString("ciudad_residencia"));
            poner(v, "profesion", rs.getString("profesion"));
            poner(v, "salario_base", pesos(rs.getBigDecimal("salario_base")));
            poner(v, "eps", rs.getString("eps"));
            poner(v, "arl", rs.getString("arl"));
            poner(v, "fondo_pension", rs.getString("fondo_pension"));
            poner(v, "caja_compensacion", rs.getString("caja_compensacion"));
            return v;
        }, empleadoId.valor());
        return filas.isEmpty() ? Map.of() : filas.get(0);
    }

    private static void poner(Map<String, String> v, String codigo, String valor) {
        if (valor != null && !valor.isBlank()) v.put(codigo, valor.strip());
    }

    private static String tipoDeDocumento(String codigo) {
        if (codigo == null) return null;
        return switch (codigo) {
            case "CC" -> "Cédula de ciudadanía";
            case "CE" -> "Cédula de extranjería";
            case "PASAPORTE" -> "Pasaporte";
            case "PERMISO_ESPECIAL" -> "Permiso especial de permanencia";
            default -> codigo;
        };
    }

    /** «15 de enero de 2026», igual que las fechas del contrato. */
    private static String fecha(Date d) {
        if (d == null) return null;
        LocalDate f = d.toLocalDate();
        return f.getDayOfMonth() + " de " + MESES[f.getMonthValue() - 1] + " de " + f.getYear();
    }

    /** «$ 2.100.000»: sin decimales si no los tiene, separador de miles con punto. */
    private static String pesos(BigDecimal valor) {
        if (valor == null) return null;
        DecimalFormatSymbols s = new DecimalFormatSymbols(Locale.of("es", "CO"));
        s.setGroupingSeparator('.');
        s.setDecimalSeparator(',');
        DecimalFormat f = new DecimalFormat(valor.stripTrailingZeros().scale() > 0 ? "#,##0.00" : "#,##0", s);
        return "$ " + f.format(valor);
    }
}
