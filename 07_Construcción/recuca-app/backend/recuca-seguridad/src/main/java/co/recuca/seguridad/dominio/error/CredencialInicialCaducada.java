package co.recuca.seguridad.dominio.error;

import co.recuca.compartido.dominio.ErrorDeDominio;

/**
 * Pasaron los treinta días de la credencial inicial sin que se cambiara
 * (RF-USR-13). Solo el administrador puede rehabilitar el acceso (RF-USR-07).
 */
public class CredencialInicialCaducada extends ErrorDeDominio {
    public CredencialInicialCaducada() {
        super("CREDENCIAL_INICIAL_CADUCADA",
                "La credencial inicial caducó. Solicite al administrador el restablecimiento del acceso.");
    }
}
