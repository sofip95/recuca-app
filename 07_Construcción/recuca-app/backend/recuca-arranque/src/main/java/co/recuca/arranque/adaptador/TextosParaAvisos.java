package co.recuca.arranque.adaptador;

import co.recuca.compartido.dominio.EmpleadoId;
import co.recuca.contratos.dominio.TipoContrato;
import co.recuca.novedades.dominio.TipoDeNovedad;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

/**
 * Cómo se nombran personas, fechas, tipos y plazos en los avisos que lee la
 * gente (DEC-212): «Camila Restrepo Gómez» y no «empleado 13», «31/12/2026» y
 * no «2026-12-31», «1 mes» y no «1 MESES». Los literales internos siguen siendo
 * los de la base; esto solo los traduce al mostrarlos.
 */
@Component
public class TextosParaAvisos {

    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final JdbcTemplate jdbc;

    public TextosParaAvisos(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    /** Nombres y apellidos; si la ficha no aparece, el número, para no perder la referencia. */
    public String nombreDe(EmpleadoId empleado) {
        return jdbc.queryForList("SELECT nombres || ' ' || apellidos FROM empleados.empleado WHERE id = ?",
                        String.class, empleado.valor())
                .stream().findFirst().orElse("el empleado n.º " + empleado.valor());
    }

    static String fecha(LocalDate fecha) {
        return fecha == null ? "una fecha sin registrar" : FECHA.format(fecha);
    }

    /** «1 mes», «2 meses», «15 días». */
    static String plazo(int cantidad, String unidad) {
        boolean uno = cantidad == 1;
        return cantidad + " " + ("MESES".equals(unidad) ? (uno ? "mes" : "meses") : (uno ? "día" : "días"));
    }

    static String tipo(TipoContrato tipo) {
        return switch (tipo) {
            case TERMINO_FIJO_TIEMPO_PARCIAL -> "a término fijo de tiempo parcial";
            case TERMINO_FIJO_PRESENCIAL -> "a término fijo presencial";
            case TERMINO_FIJO_INFERIOR_A_UN_ANO -> "a término fijo inferior a un año";
            case TERMINO_INDEFINIDO_TIEMPO_PARCIAL -> "a término indefinido de tiempo parcial";
            case TERMINO_INDEFINIDO -> "a término indefinido";
            case OCASIONAL_ACCIDENTAL_TRANSITORIO -> "ocasional, accidental o transitorio";
        };
    }

    static String tipo(TipoDeNovedad tipo) {
        return switch (tipo) {
            case VACACIONES -> "vacaciones";
            case PERMISO -> "permiso";
            case LICENCIA_DE_MATERNIDAD -> "licencia de maternidad";
            case LICENCIA_DE_PATERNIDAD -> "licencia de paternidad";
            case LICENCIA_DE_LUTO -> "licencia de luto";
            case LICENCIA_DE_CALAMIDAD_DOMESTICA -> "licencia de calamidad doméstica";
            case INCAPACIDAD_DE_ORIGEN_COMUN -> "incapacidad de origen común";
            case AUSENCIA_INJUSTIFICADA -> "ausencia injustificada";
            case EVENTO_CAPACITACION -> "evento o capacitación";
            case ACCIDENTE_DE_TRABAJO -> "accidente de trabajo";
            case ENFERMEDAD_LABORAL -> "enfermedad laboral";
            case SANCION_DISCIPLINARIA -> "sanción disciplinaria";
        };
    }
}
