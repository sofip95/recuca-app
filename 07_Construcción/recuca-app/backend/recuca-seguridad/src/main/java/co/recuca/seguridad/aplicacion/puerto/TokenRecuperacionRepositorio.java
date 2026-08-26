package co.recuca.seguridad.aplicacion.puerto;

import co.recuca.compartido.dominio.CuentaAccesoId;
import co.recuca.seguridad.dominio.TokenRecuperacion;

import java.util.Optional;

/**
 * Enlaces de recuperación de un solo uso (RF-USR-06, CU-128).
 *
 * <p>Se guarda la huella del token, nunca el token: el criterio de aceptación 6
 * de CU-128 lo exige de forma expresa, y por el mismo motivo que en las
 * sesiones —un volcado de la tabla no debe servir para tomar cuentas ajenas—.</p>
 */
public interface TokenRecuperacionRepositorio {

    Optional<TokenRecuperacion> porHuella(String tokenHash);

    TokenRecuperacion guardar(TokenRecuperacion token);

    /**
     * INV-TOK-02: al emitir uno nuevo, el anterior de la misma cuenta se marca
     * usado. Sin esto, cada solicitud repetida dejaría vivo un enlace más, y
     * bastaría con pedir varios para multiplicar la ventana de ataque.
     */
    int invalidarLosDeLaCuenta(CuentaAccesoId cuentaAccesoId);
}
