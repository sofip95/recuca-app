package co.recuca.empleados.dominio;

import co.recuca.compartido.dominio.ReglaDeNegocioViolada;

import java.math.BigDecimal;

/**
 * Validaciones de forma compartidas por los objetos de valor de la ficha
 * (CU-007 paso 4, CU-008 paso 4, FE-02 y FE-03 respectivamente).
 *
 * <h2>Qué valida esto y qué NO</h2>
 *
 * <p>Aquí solo se comprueba <b>la forma</b>: obligatoriedad, longitud máxima y
 * signo. Las <b>reglas de negocio</b> —cédula única, correo único, coherencia
 * entre fechas— las hace cumplir la base de datos y no se repiten en Java
 * (DEC-050): duplicarlas produciría dos verdades que se separan con el tiempo, y
 * la de Java sería la peor, porque no ve las escrituras concurrentes.</p>
 *
 * <p>La longitud sí se valida aquí, y no es una duplicación de
 * {@code varchar(n)}: sin ella, un nombre de 200 caracteres llegaría a la base y
 * volvería como un error de truncamiento en inglés que nombra una columna, en
 * lugar del mensaje de FE-02 que señala el campo. Es traducción, no regla.</p>
 */
final class Textos {

    private Textos() {}

    /** Texto obligatorio, recortado, con tope de longitud. */
    static String obligatorio(String valor, String campo, int maximo) {
        String limpio = valor == null ? "" : valor.strip();
        if (limpio.isEmpty()) {
            throw new ReglaDeNegocioViolada("CAMPO_OBLIGATORIO_VACIO",
                    "El campo «" + campo + "» es obligatorio (CU-007 FE-02).");
        }
        return conTope(limpio, campo, maximo);
    }

    /**
     * Texto opcional. Devuelve {@code null} cuando llega vacío o en blanco.
     *
     * <p>Vacío y nulo se unifican a propósito: la columna es anulable y un
     * formulario web envía cadena vacía donde el usuario no escribió nada.
     * Guardar {@code ""} produciría fichas donde «sin profesión» y «profesión en
     * blanco» son estados distintos que nadie sabe distinguir después.</p>
     */
    static String opcional(String valor, String campo, int maximo) {
        String limpio = valor == null ? "" : valor.strip();
        return limpio.isEmpty() ? null : conTope(limpio, campo, maximo);
    }

    private static String conTope(String limpio, String campo, int maximo) {
        if (limpio.length() > maximo) {
            throw new ReglaDeNegocioViolada("CAMPO_DEMASIADO_LARGO",
                    "El campo «" + campo + "» no puede superar los " + maximo + " caracteres.");
        }
        return limpio;
    }

    /** Importe obligatorio y no negativo, en pesos. */
    static BigDecimal importeObligatorio(BigDecimal valor, String campo) {
        if (valor == null) {
            throw new ReglaDeNegocioViolada("CAMPO_OBLIGATORIO_VACIO",
                    "El campo «" + campo + "» es obligatorio (CU-007 FE-02).");
        }
        return importe(valor, campo);
    }

    /** Importe opcional; si viene, no negativo. */
    static BigDecimal importeOpcional(BigDecimal valor, String campo) {
        return valor == null ? null : importe(valor, campo);
    }

    private static BigDecimal importe(BigDecimal valor, String campo) {
        if (valor.signum() < 0) {
            throw new ReglaDeNegocioViolada("IMPORTE_NEGATIVO",
                    "El campo «" + campo + "» no puede ser negativo.");
        }
        // La columna es numeric(14,2): más decimales se redondearían en silencio
        // al escribir, y la ficha mostraría después un valor que nadie tecleó.
        return valor.setScale(2, java.math.RoundingMode.HALF_UP);
    }

    static int noNegativo(int valor, String campo) {
        if (valor < 0) {
            throw new ReglaDeNegocioViolada("CANTIDAD_NEGATIVA",
                    "El campo «" + campo + "» no puede ser negativo.");
        }
        return valor;
    }
}
