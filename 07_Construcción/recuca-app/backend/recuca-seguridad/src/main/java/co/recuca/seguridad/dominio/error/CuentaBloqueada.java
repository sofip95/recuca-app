package co.recuca.seguridad.dominio.error;

import co.recuca.compartido.dominio.ErrorDeDominio;

import java.time.Instant;

/** La cuenta está bloqueada temporalmente por intentos fallidos (RF-USR-09). */
public class CuentaBloqueada extends ErrorDeDominio {

    private final Instant hasta;

    public CuentaBloqueada(Instant hasta) {
        super("CUENTA_BLOQUEADA",
                "La cuenta está bloqueada temporalmente por intentos fallidos. Intente más tarde.");
        this.hasta = hasta;
    }

    /**
     * Para la auditoría y para la notificación al administrador (RF-USR-15).
     * No se envía al cliente: revelar cuándo termina el bloqueo le dice a quien
     * ataca exactamente cuándo reanudar.
     */
    public Instant hasta() {
        return hasta;
    }
}
