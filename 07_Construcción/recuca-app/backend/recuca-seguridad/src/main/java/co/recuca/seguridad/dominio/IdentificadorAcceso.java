package co.recuca.seguridad.dominio;

import co.recuca.compartido.dominio.ReglaDeNegocioViolada;

import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Correo con el que se inicia sesión (RF-USR-01, DEC-015).
 *
 * <p>Se normaliza a minúsculas al construirse. La columna es {@code citext}, de
 * modo que la base ya trata {@code Ana@recuca.com} y {@code ana@recuca.com}
 * como el mismo valor; normalizar aquí evita que dos objetos que representan la
 * misma identidad resulten distintos con {@code equals} y que una comprobación
 * en memoria discrepe de la que hace el índice único.</p>
 */
public record IdentificadorAcceso(String valor) {

    // Deliberadamente laxa: valida la forma, no la existencia del buzón. Un
    // patrón estricto rechaza direcciones válidas y no acepta ninguna inválida
    // menos; lo que confirma que un correo funciona es el envío, no la regex.
    private static final Pattern FORMA = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[A-Za-z]{2,}$");
    private static final int LONGITUD_MAXIMA = 255;

    public IdentificadorAcceso {
        if (valor == null || valor.isBlank()) {
            throw new ReglaDeNegocioViolada("CORREO_VACIO", "El correo de acceso es obligatorio.");
        }
        valor = valor.trim().toLowerCase(Locale.ROOT);
        if (valor.length() > LONGITUD_MAXIMA) {
            throw new ReglaDeNegocioViolada("CORREO_DEMASIADO_LARGO",
                    "El correo no puede superar " + LONGITUD_MAXIMA + " caracteres.");
        }
        if (!FORMA.matcher(valor).matches()) {
            throw new ReglaDeNegocioViolada("CORREO_INVALIDO",
                    "El correo no tiene un formato válido.");
        }
    }

    public static IdentificadorAcceso de(String valor) {
        return new IdentificadorAcceso(valor);
    }

    @Override
    public String toString() {
        return valor;
    }
}
