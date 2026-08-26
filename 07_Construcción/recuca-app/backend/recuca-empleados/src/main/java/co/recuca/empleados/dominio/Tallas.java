package co.recuca.empleados.dominio;

/**
 * Grupo TALLAS del Anexo D. Las tres son opcionales en el registro y las consume
 * la dotación y la entrega de EPP (M10).
 *
 * <p>Son texto y no un catálogo, a diferencia del turno o la etnia, porque no se
 * agregan ni se filtran por ellas: nadie construye un gráfico de tallas de
 * calzado. La razón que obliga a catálogo —que dos formas de escribir lo mismo
 * rompan un filtro— no aplica aquí.</p>
 */
public record Tallas(String superior, String inferior, String calzado) {

    public static final Tallas VACIAS = new Tallas(null, null, null);

    public Tallas {
        superior = Textos.opcional(superior, "talla superior", 20);
        inferior = Textos.opcional(inferior, "talla inferior", 20);
        calzado = Textos.opcional(calzado, "talla de calzado", 20);
    }
}
