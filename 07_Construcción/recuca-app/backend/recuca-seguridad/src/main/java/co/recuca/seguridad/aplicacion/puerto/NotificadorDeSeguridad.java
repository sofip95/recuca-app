package co.recuca.seguridad.aplicacion.puerto;

import co.recuca.seguridad.dominio.CuentaAcceso;
import co.recuca.seguridad.dominio.TokenDeSesion;

/**
 * Avisos de seguridad al administrador (RF-USR-15), que salen además por correo
 * para que sigan siendo accesibles cuando el administrador no pueda entrar al
 * sistema. Es la única excepción al canal interno de RF-NOT-06.
 */
public interface NotificadorDeSeguridad {

    void cuentaBloqueadaPorIntentos(CuentaAcceso cuenta);

    /** RF-USR-14: cada uso de la cuenta de respaldo se notifica de forma inmediata. */
    void cuentaDeRespaldoUsada(CuentaAcceso cuenta);

    /**
     * Aviso de cuenta creada o credencial reemitida (CU-003 paso 10, CU-130 paso 9).
     *
     * <p><b>El aviso NO transporta la contraseña</b>, ni siquiera cifrada. El
     * titular ya conoce su cédula, y enviarla dejaría una copia permanente de una
     * credencial válida en un buzón fuera del control del sistema. La firma de
     * este método no admite la contraseña justamente para que nadie pueda
     * incluirla por descuido.</p>
     *
     * <p><b>Devuelve si el titular recibió el aviso por correo</b> (DEC-205):
     * su usuario, que la contraseña inicial es su número de documento y que debe
     * cambiarla al primer ingreso. Falso si el sistema no tiene servidor de
     * correo o el envío falló; entonces el administrador debe comunicárselo por
     * otro medio. Nunca lanza por un fallo del correo: crear la cuenta o
     * restablecerla no depende de que el aviso llegue (CU-003 FE-05, CU-130
     * FE-03).</p>
     */
    boolean credencialInicialEmitida(CuentaAcceso cuenta);

    /**
     * Enlace de recuperación (CU-128 paso 4). Recibe el token EN CLARO porque es
     * lo único que se envía al usuario; en la base solo queda su huella.
     */
    void enlaceDeRecuperacion(CuentaAcceso cuenta, TokenDeSesion token);

    /** CU-128 paso 9 y CU-129 paso 8: aviso de que la contraseña fue modificada. */
    void contrasenaModificada(CuentaAcceso cuenta);

    /** CU-004 paso 5: resultado de la deshabilitación por retiro. */
    void cuentaDeshabilitadaPorRetiro(CuentaAcceso cuenta, int sesionesCerradas);
}
