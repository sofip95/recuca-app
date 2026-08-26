package co.recuca.arranque.adaptador;

import co.recuca.seguridad.aplicacion.puerto.NotificadorDeSeguridad;
import co.recuca.seguridad.dominio.CuentaAcceso;
import co.recuca.seguridad.dominio.TokenDeSesion;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * Implementación provisional del puerto de avisos de seguridad.
 *
 * <p><b>Es un marcador de posición explícito, no la implementación final.</b>
 * RF-USR-15 exige que estos avisos salgan por correo, además del canal interno,
 * para que sigan siendo accesibles cuando el administrador no pueda entrar al
 * sistema. Eso corresponde a M14, que aún no está construido: el orden de
 * desarrollo del catálogo sitúa M14 en el bloque 2 y M01 en el 1.</p>
 *
 * <p>Se deja escribiendo en la traza —en lugar de vacío— para que la ausencia de
 * la notificación sea visible durante el desarrollo. Un método vacío con un
 * comentario «pendiente» se olvida; una línea WARN en cada arranque, no.</p>
 */
@Component
public class NotificadorPorRegistro implements NotificadorDeSeguridad {

    private static final Logger log = LoggerFactory.getLogger(NotificadorPorRegistro.class);

    @Override
    public void cuentaBloqueadaPorIntentos(CuentaAcceso cuenta) {
        log.warn("PENDIENTE M14/RF-USR-15 · Aviso no enviado: cuenta bloqueada por intentos fallidos {}", cuenta);
    }

    @Override
    public void cuentaDeRespaldoUsada(CuentaAcceso cuenta) {
        log.warn("PENDIENTE M14/RF-USR-14 · Aviso no enviado: uso de la cuenta de respaldo {}", cuenta);
    }

    @Override
    public void credencialInicialEmitida(CuentaAcceso cuenta) {
        log.warn("PENDIENTE M14/RF-USR-13 · Aviso no enviado: credencial inicial emitida para {}", cuenta);
    }

    @Override
    public void enlaceDeRecuperacion(CuentaAcceso cuenta, TokenDeSesion token) {
        // El token NO se escribe en la traza. Un registro de aplicación se
        // conserva, se copia a herramientas de observabilidad y lo lee gente que
        // no debería poder tomar la cuenta de nadie. Que este aviso hoy no llegue
        // a su destino es una carencia conocida; volcarlo al log sería un defecto.
        log.warn("PENDIENTE M14/RF-USR-06 · Enlace de recuperación NO enviado para {}. "
               + "El token no se registra por seguridad; el usuario no podrá completar CU-128 "
               + "hasta que exista el canal de correo.", cuenta);
    }

    @Override
    public void contrasenaModificada(CuentaAcceso cuenta) {
        log.warn("PENDIENTE M14/RF-USR-15 · Aviso no enviado: contraseña modificada de {}", cuenta);
    }

    @Override
    public void cuentaDeshabilitadaPorRetiro(CuentaAcceso cuenta, int sesionesCerradas) {
        log.warn("PENDIENTE M14/RF-USR-11 · Aviso no enviado: cuenta deshabilitada por retiro {} "
               + "({} sesiones cerradas)", cuenta, sesionesCerradas);
    }
}
