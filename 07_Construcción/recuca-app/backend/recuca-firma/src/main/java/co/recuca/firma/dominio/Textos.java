package co.recuca.firma.dominio;

import co.recuca.compartido.dominio.ReglaDeNegocioViolada;

/**
 * Validaciones de forma compartidas por los objetos de valor de M15.
 *
 * <p>Solo la forma —obligatoriedad y longitud máxima—, no las reglas de
 * negocio: esas las hace cumplir la base. Duplicado a propósito del homónimo
 * de otros módulos (DEC-066): importar el de otro acoplaría este módulo a
 * uno que no le compete.</p>
 */
final class Textos {

    private Textos() {}

    static String obligatorio(String valor, String campo, int maximo) {
        String limpio = valor == null ? "" : valor.strip();
        if (limpio.isEmpty()) {
            throw new ReglaDeNegocioViolada("CAMPO_OBLIGATORIO_VACIO",
                    "El campo «" + campo + "» es obligatorio.");
        }
        if (limpio.length() > maximo) {
            throw new ReglaDeNegocioViolada("CAMPO_DEMASIADO_LARGO",
                    "El campo «" + campo + "» no puede superar los " + maximo + " caracteres.");
        }
        return limpio;
    }

    static String opcional(String valor, String campo, int maximo) {
        String limpio = valor == null ? "" : valor.strip();
        if (limpio.isEmpty()) {
            return null;
        }
        if (limpio.length() > maximo) {
            throw new ReglaDeNegocioViolada("CAMPO_DEMASIADO_LARGO",
                    "El campo «" + campo + "» no puede superar los " + maximo + " caracteres.");
        }
        return limpio;
    }
}
