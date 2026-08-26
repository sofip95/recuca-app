package co.recuca.seguridad.dominio.error;

import co.recuca.compartido.dominio.ErrorDeDominio;

/**
 * RN-20: mientras el cambio obligatorio de contraseña esté pendiente, la sesión
 * es restringida y el servidor rechaza toda petición distinta de ese cambio.
 * La comprobación va en el servidor, no en la interfaz: ocultar el menú no
 * impide llamar al endpoint.
 */
public class OperacionNoPermitidaEnSesionRestringida extends ErrorDeDominio {
    public OperacionNoPermitidaEnSesionRestringida() {
        super("SESION_RESTRINGIDA",
                "Debe cambiar su contraseña antes de usar cualquier otra funcionalidad.");
    }
}
