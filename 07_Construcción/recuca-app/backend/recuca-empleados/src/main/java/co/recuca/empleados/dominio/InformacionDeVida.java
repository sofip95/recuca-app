package co.recuca.empleados.dominio;

/**
 * Grupo INFORMACION_DE_VIDA del Anexo D. Los tres campos son opcionales.
 *
 * <h2>Hábitos de vida y salud</h2>
 *
 * <p>Es un dato de salud, categoría sensible del artículo 5 de la Ley 1581, y su
 * columna es {@code bytea} porque va <b>cifrada</b> (criterio C10). El dominio lo
 * maneja en claro, como debe: cifrar es una preocupación de la infraestructura y
 * un agregado que supiera de claves no podría probarse sin ellas. El cifrado
 * ocurre en el adaptador de persistencia, en el único punto por el que este
 * campo entra y sale de la base.</p>
 *
 * <p><b>Consecuencia que conviene tener presente:</b> este campo no puede
 * filtrarse ni buscarse en SQL, y es correcto que no pueda. Ningún caso de uso lo
 * pide: CU-019 lo exporta, CU-016 no filtra por él.</p>
 */
public record InformacionDeVida(String habitosVidaSalud,
                                String desplazamientoCasaTrabajo,
                                String hobby) {

    /** Ninguno de los tres diligenciado, que es un estado válido (CU-007 FA-01). */
    public static final InformacionDeVida VACIA = new InformacionDeVida(null, null, null);

    public InformacionDeVida {
        // Sin tope de longitud declarado en la columna (es bytea), pero sí uno
        // razonable: es un campo de texto libre y nada impide que alguien pegue
        // un documento entero, que después habría que cifrar y descifrar en cada
        // lectura de la ficha.
        habitosVidaSalud = Textos.opcional(habitosVidaSalud, "hábitos de vida y salud", 2000);
        desplazamientoCasaTrabajo = Textos.opcional(
                desplazamientoCasaTrabajo, "desplazamiento casa-trabajo", 160);
        hobby = Textos.opcional(hobby, "hobby", 255);
    }
}
