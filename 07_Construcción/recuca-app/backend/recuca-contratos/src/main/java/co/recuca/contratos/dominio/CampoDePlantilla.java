package co.recuca.contratos.dominio;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;

/**
 * Un campo variable que una plantilla de contrato puede usar, escrito en el
 * Word como {@code {{codigo}}} (CU-036, DEC-202).
 *
 * <p>{@code origen} es el de {@code contratos.campo_variable_plantilla}:
 * {@code EMPLEADO} si el valor sale de la ficha (sus códigos son los de
 * {@code empleados.campo_empleado}), {@code CONTRATO} si sale del propio
 * contrato o del momento de generar.</p>
 *
 * <h2>Por qué una lista cerrada y no toda la ficha</h2>
 *
 * <p>CU-036 paso 6 exige validar que cada campo «corresponda a datos
 * existentes». Se ofrecen solo los que tienen sentido en un contrato
 * laboral. Quedan fuera a propósito los datos médicos, sociodemográficos y de
 * tallas: un contrato no los necesita, y ponerlos al alcance de una plantilla
 * los llevaría a un documento que circula fuera del sistema (Ley 1581,
 * minimización).</p>
 */
public record CampoDePlantilla(String codigo, Origen origen, String descripcion) {

    public enum Origen { EMPLEADO, CONTRATO }

    private static final Map<String, CampoDePlantilla> CATALOGO;

    static {
        Map<String, CampoDePlantilla> c = new LinkedHashMap<>();
        // Ficha del empleado (códigos de empleados.campo_empleado).
        agregar(c, "nombres", Origen.EMPLEADO, "Nombres del empleado");
        agregar(c, "apellidos", Origen.EMPLEADO, "Apellidos del empleado");
        agregar(c, "identidad_tipo", Origen.EMPLEADO, "Tipo de documento de identidad (p. ej. «Cédula de ciudadanía»)");
        agregar(c, "identidad_numero", Origen.EMPLEADO, "Número del documento de identidad");
        agregar(c, "identidad_fecha_expedicion", Origen.EMPLEADO, "Fecha de expedición del documento");
        agregar(c, "fecha_nacimiento", Origen.EMPLEADO, "Fecha de nacimiento");
        agregar(c, "correo", Origen.EMPLEADO, "Correo electrónico");
        agregar(c, "celular", Origen.EMPLEADO, "Celular");
        agregar(c, "ciudad_residencia", Origen.EMPLEADO, "Ciudad de residencia");
        agregar(c, "profesion", Origen.EMPLEADO, "Profesión u oficio");
        agregar(c, "salario_base", Origen.EMPLEADO, "Salario base, en pesos (p. ej. «$ 2.100.000»)");
        agregar(c, "eps", Origen.EMPLEADO, "EPS");
        agregar(c, "arl", Origen.EMPLEADO, "ARL");
        agregar(c, "fondo_pension", Origen.EMPLEADO, "Fondo de pensiones");
        agregar(c, "caja_compensacion", Origen.EMPLEADO, "Caja de compensación");
        // Del propio contrato, o del momento de generar.
        agregar(c, "tipo_contrato", Origen.CONTRATO, "Tipo de contrato (p. ej. «Término fijo, presencial»)");
        agregar(c, "cargo", Origen.CONTRATO, "Cargo del contrato");
        agregar(c, "area_dependencia", Origen.CONTRATO, "Área o dependencia del contrato");
        agregar(c, "fecha_inicio", Origen.CONTRATO, "Fecha de inicio del contrato");
        agregar(c, "fecha_terminacion", Origen.CONTRATO,
                "Fecha de terminación (solo contratos a término fijo; un indefinido no la tiene)");
        agregar(c, "periodo_de_prueba", Origen.CONTRATO, "Duración del periodo de prueba (p. ej. «2 meses»)");
        agregar(c, "fecha_fin_periodo_de_prueba", Origen.CONTRATO, "Fecha en que termina el periodo de prueba");
        agregar(c, "fecha_generacion", Origen.CONTRATO, "Fecha en que se genera el documento");
        CATALOGO = Collections.unmodifiableMap(c);
    }

    private static void agregar(Map<String, CampoDePlantilla> c, String codigo, Origen origen, String descripcion) {
        c.put(codigo, new CampoDePlantilla(codigo, origen, descripcion));
    }

    /** Todos los campos que una plantilla puede usar, en el orden en que se muestran. */
    public static List<CampoDePlantilla> catalogo() {
        return List.copyOf(CATALOGO.values());
    }

    public static Optional<CampoDePlantilla> porCodigo(String codigo) {
        return Optional.ofNullable(CATALOGO.get(codigo));
    }

    /** Las marcas que no son ningún campo del catálogo (CU-036 FE-01), ordenadas. */
    public static Set<String> desconocidas(Set<String> marcas) {
        Set<String> fuera = new TreeSet<>();
        for (String m : marcas) {
            if (!CATALOGO.containsKey(m)) fuera.add(m);
        }
        return fuera;
    }
}
