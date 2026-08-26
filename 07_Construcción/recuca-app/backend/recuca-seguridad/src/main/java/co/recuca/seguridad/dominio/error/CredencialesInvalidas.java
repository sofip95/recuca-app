package co.recuca.seguridad.dominio.error;

import co.recuca.compartido.dominio.ErrorDeDominio;

/**
 * Credenciales incorrectas.
 *
 * <p>El mensaje es deliberadamente idéntico tanto si la cuenta no existe como si
 * la contraseña no coincide. Distinguirlos convierte el formulario de acceso en
 * un oráculo que confirma qué correos están registrados (OWASP A07, enumeración
 * de usuarios). Quien de verdad se equivocó de contraseña no necesita que el
 * sistema se lo precise; quien está probando correos ajenos, sí.</p>
 */
public class CredencialesInvalidas extends ErrorDeDominio {
    public CredencialesInvalidas() {
        super("CREDENCIALES_INVALIDAS", "El correo o la contraseña no son correctos.");
    }
}
