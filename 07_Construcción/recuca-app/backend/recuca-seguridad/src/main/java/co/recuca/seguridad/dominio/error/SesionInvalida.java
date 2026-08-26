package co.recuca.seguridad.dominio.error;

import co.recuca.compartido.dominio.ErrorDeDominio;

/** El token no corresponde a ninguna sesión activa, o la sesión expiró (RF-USR-10). */
public class SesionInvalida extends ErrorDeDominio {
    public SesionInvalida() {
        super("SESION_INVALIDA", "La sesión no es válida o expiró. Inicie sesión de nuevo.");
    }
}
