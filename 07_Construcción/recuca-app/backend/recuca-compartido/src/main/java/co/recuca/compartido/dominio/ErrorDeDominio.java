package co.recuca.compartido.dominio;

/**
 * Raíz de los errores que expresan una regla de negocio incumplida.
 *
 * <p>Es intencionadamente no comprobada. Una regla de negocio violada no es una
 * condición que el llamador deba manejar caso por caso: significa que la
 * operación no debe completarse, y la capa externa la traduce a una respuesta
 * HTTP en un solo lugar. Obligar a declararla propagaría {@code throws} por
 * toda la aplicación sin que nadie la capture antes del borde.</p>
 */
public abstract class ErrorDeDominio extends RuntimeException {

    private final String codigo;

    protected ErrorDeDominio(String codigo, String mensaje) {
        super(mensaje);
        this.codigo = codigo;
    }

    /** Código estable para la respuesta al cliente y para las pruebas. */
    public String codigo() {
        return codigo;
    }
}
