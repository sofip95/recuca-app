package co.recuca.seguridad.dominio.error;

import co.recuca.compartido.dominio.ErrorDeDominio;

/** La cuenta está deshabilitada, normalmente por retiro del empleado (RN-11, RF-USR-11). */
public class CuentaDeshabilitada extends ErrorDeDominio {
    public CuentaDeshabilitada() {
        super("CUENTA_DESHABILITADA",
                "La cuenta no está habilitada. Comuníquese con el administrador.");
    }
}
