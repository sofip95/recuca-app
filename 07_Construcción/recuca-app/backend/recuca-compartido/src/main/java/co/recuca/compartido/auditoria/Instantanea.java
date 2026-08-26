package co.recuca.compartido.auditoria;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Construye el JSON de {@code valor_anterior} y {@code valor_nuevo} de un asiento.
 *
 * <h2>Por qué no se concatena a mano</h2>
 *
 * <p>Escribir <code>"{\"nombre\":\"" + nombre + "\"}"</code> parece inofensivo y
 * no lo es. JSON prohíbe los caracteres de control U+0000 a U+001F sin escapar
 * dentro de una cadena, y el analizador {@code jsonb} de PostgreSQL es estricto.
 * Un cargo llamado {@code "Mesero\nJefe de turno"} —pegado desde un documento,
 * que es exactamente como se cargan estos catálogos— produce JSON inválido.</p>
 *
 * <p>Y la secuencia de fallo sería la peor posible: el cargo ya está guardado
 * cuando el asiento estalla, de modo que el usuario recibe un error, el cambio
 * existe y la bitácora no lo registra.</p>
 *
 * <p><b>Prohibición que hereda del asiento:</b> ningún valor puesto aquí puede ser
 * una contraseña, un hash, un token ni una credencial, ni siquiera cifrados
 * (Anexo H). La bitácora se conserva de forma indefinida y es de solo inserción:
 * un secreto escrito aquí queda expuesto para siempre.</p>
 */
public final class Instantanea {

    private final Map<String, Object> campos = new LinkedHashMap<>();

    private Instantanea() {}

    public static Instantanea de() {
        return new Instantanea();
    }

    public Instantanea con(String campo, String valor) {
        campos.put(campo, valor);
        return this;
    }

    public Instantanea con(String campo, Number valor) {
        campos.put(campo, valor);
        return this;
    }

    public Instantanea con(String campo, Boolean valor) {
        campos.put(campo, valor);
        return this;
    }

    /** El JSON resultante, listo para {@code ?::jsonb}. */
    public String json() {
        StringBuilder sb = new StringBuilder("{");
        boolean primero = true;
        for (Map.Entry<String, Object> e : campos.entrySet()) {
            if (!primero) {
                sb.append(',');
            }
            primero = false;
            sb.append('"').append(escapar(e.getKey())).append("\":");
            Object v = e.getValue();
            if (v == null) {
                sb.append("null");
            } else if (v instanceof Number || v instanceof Boolean) {
                sb.append(v);
            } else {
                sb.append('"').append(escapar(v.toString())).append('"');
            }
        }
        return sb.append('}').toString();
    }

    @Override
    public String toString() {
        return json();
    }

    /** Escapa lo que JSON exige, incluidos los caracteres de control. */
    private static String escapar(String s) {
        StringBuilder sb = new StringBuilder(s.length() + 8);
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            switch (c) {
                case '"'  -> sb.append("\\\"");
                case '\\' -> sb.append("\\\\");
                case '\n' -> sb.append("\\n");
                case '\r' -> sb.append("\\r");
                case '\t' -> sb.append("\\t");
                case '\b' -> sb.append("\\b");
                case '\f' -> sb.append("\\f");
                default -> {
                    if (c < 0x20) {
                        sb.append(String.format("\\u%04x", (int) c));
                    } else {
                        sb.append(c);
                    }
                }
            }
        }
        return sb.toString();
    }
}
