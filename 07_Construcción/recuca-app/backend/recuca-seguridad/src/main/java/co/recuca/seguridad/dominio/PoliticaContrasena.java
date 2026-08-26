package co.recuca.seguridad.dominio;

import co.recuca.seguridad.dominio.error.ContrasenaNoCumplePolitica;

import java.util.ArrayList;
import java.util.List;

/**
 * Política de contraseñas de RF-USR-08.
 *
 * <p>Las cuatro reglas del requisito:</p>
 * <ol>
 *   <li>longitud mínima de doce caracteres;</li>
 *   <li>no figurar en listas de contraseñas comprometidas;</li>
 *   <li>no coincidir con las cinco anteriores del titular;</li>
 *   <li>no coincidir con el número de documento de su titular.</li>
 * </ol>
 *
 * <p><b>Lo que esta política NO exige, y es deliberado:</b> no obliga a mezclar
 * mayúsculas, dígitos y símbolos. RF-USR-08 no lo pide, y las guías actuales
 * —NIST SP 800-63B— desaconsejan esas reglas de composición: empujan a patrones
 * predecibles del tipo {@code Recuca2026!} y no aumentan la entropía real. La
 * longitud y el contraste contra listas de contraseñas filtradas sí lo hacen.
 * Si en algún momento se decide añadirlas, debe quedar como decisión
 * documentada, porque contradice el criterio vigente.</p>
 *
 * <p>La comprobación 2 y la 3 dependen de datos externos y llegan como
 * parámetros; esta clase no consulta nada.</p>
 */
public final class PoliticaContrasena {

    public static final int LONGITUD_MINIMA = 12;
    public static final int CONTRASENAS_ANTERIORES_VETADAS = 5;

    private final int longitudMinima;

    public PoliticaContrasena() {
        this(LONGITUD_MINIMA);
    }

    public PoliticaContrasena(int longitudMinima) {
        this.longitudMinima = longitudMinima;
    }

    /**
     * @param propuesta          contraseña que el usuario quiere establecer
     * @param comprometida       true si aparece en una lista de contraseñas filtradas
     * @param coincideConAnterior true si coincide con alguna de las cinco anteriores
     * @param documentoDelTitular número de documento del titular, o null para la cuenta de respaldo
     * @throws ContrasenaNoCumplePolitica con todos los incumplimientos a la vez
     */
    public void exigirCumplimiento(ContrasenaEnClaro propuesta,
                                   boolean comprometida,
                                   boolean coincideConAnterior,
                                   String documentoDelTitular) {
        List<String> incumplimientos = new ArrayList<>();

        if (propuesta.longitud() < longitudMinima) {
            incumplimientos.add("Debe tener al menos " + longitudMinima + " caracteres.");
        }
        if (comprometida) {
            incumplimientos.add("Aparece en listas públicas de contraseñas filtradas; elija otra.");
        }
        if (coincideConAnterior) {
            incumplimientos.add("No puede repetir ninguna de sus últimas "
                    + CONTRASENAS_ANTERIORES_VETADAS + " contraseñas.");
        }
        if (documentoDelTitular != null && propuesta.coincideCon(documentoDelTitular)) {
            incumplimientos.add("No puede ser igual a su número de documento.");
        }

        if (!incumplimientos.isEmpty()) {
            throw new ContrasenaNoCumplePolitica(incumplimientos);
        }
    }
}
