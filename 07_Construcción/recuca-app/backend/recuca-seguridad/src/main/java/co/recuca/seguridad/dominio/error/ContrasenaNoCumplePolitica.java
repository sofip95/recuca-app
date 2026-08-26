package co.recuca.seguridad.dominio.error;

import co.recuca.compartido.dominio.ErrorDeDominio;

import java.util.List;

/**
 * La contraseña propuesta no cumple RF-USR-08.
 *
 * <p>Acumula TODOS los incumplimientos en vez de abortar en el primero. Devolver
 * uno cada vez obliga al usuario a descubrir la política por ensayo y error, y
 * el resultado práctico es que elige la contraseña más pobre que el sistema
 * acepte.</p>
 */
public class ContrasenaNoCumplePolitica extends ErrorDeDominio {

    private final List<String> incumplimientos;

    public ContrasenaNoCumplePolitica(List<String> incumplimientos) {
        super("CONTRASENA_NO_CUMPLE_POLITICA",
                "La contraseña no cumple la política: " + String.join(" ", incumplimientos));
        this.incumplimientos = List.copyOf(incumplimientos);
    }

    public List<String> incumplimientos() {
        return incumplimientos;
    }
}
