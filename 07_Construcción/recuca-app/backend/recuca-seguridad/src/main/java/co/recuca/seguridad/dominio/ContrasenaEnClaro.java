package co.recuca.seguridad.dominio;

import java.util.Arrays;

/**
 * Contraseña en claro, viva solo el tiempo de validarla y derivar su hash.
 *
 * <p>Es {@link AutoCloseable} y guarda {@code char[]}, no {@code String}, por un
 * motivo concreto: un {@code String} es inmutable y queda en el montón hasta que
 * el recolector lo retire, de modo que aparece en un volcado de memoria mucho
 * después de haberse usado. Un arreglo se puede sobrescribir en el acto.</p>
 *
 * <p>{@link #toString()} devuelve una máscara. Es la defensa contra el error más
 * frecuente y más caro de esta clase: interpolar el objeto en una traza de
 * registro y publicar la contraseña en el log.</p>
 */
public final class ContrasenaEnClaro implements AutoCloseable {

    private final char[] caracteres;
    private boolean liberada;

    private ContrasenaEnClaro(char[] caracteres) {
        this.caracteres = caracteres;
    }

    public static ContrasenaEnClaro de(char[] caracteres) {
        return new ContrasenaEnClaro(Arrays.copyOf(caracteres, caracteres.length));
    }

    /**
     * Puente para los bordes que solo entregan {@code String} —el cuerpo JSON de
     * una petición HTTP—. No puede borrar el original: ese {@code String} ya
     * existe y su limpieza corresponde al framework.
     */
    public static ContrasenaEnClaro deTextoDelBorde(String texto) {
        return new ContrasenaEnClaro(texto.toCharArray());
    }

    public char[] caracteres() {
        verificarViva();
        return caracteres;
    }

    public int longitud() {
        verificarViva();
        return caracteres.length;
    }

    public boolean coincideCon(String otro) {
        verificarViva();
        return Arrays.equals(caracteres, otro.toCharArray());
    }

    private void verificarViva() {
        if (liberada) {
            throw new IllegalStateException("La contraseña ya fue liberada de memoria.");
        }
    }

    @Override
    public void close() {
        Arrays.fill(caracteres, '\0');
        liberada = true;
    }

    @Override
    public String toString() {
        return "ContrasenaEnClaro[oculta]";
    }
}
