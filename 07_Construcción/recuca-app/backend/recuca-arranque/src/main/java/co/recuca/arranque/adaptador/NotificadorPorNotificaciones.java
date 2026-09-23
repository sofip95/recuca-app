package co.recuca.arranque.adaptador;

import co.recuca.compartido.dominio.CuentaAccesoId;
import co.recuca.notificaciones.aplicacion.casodeuso.GenerarNotificacionPorEvento;
import co.recuca.notificaciones.aplicacion.casodeuso.GenerarNotificacionPorEvento.EventoNotificable;
import co.recuca.notificaciones.aplicacion.puerto.ActorDeLaOperacion;
import co.recuca.notificaciones.dominio.CanalDeNotificacion;
import co.recuca.notificaciones.dominio.TipoDeNotificacion;
import co.recuca.seguridad.aplicacion.puerto.CuentaAccesoRepositorio;
import co.recuca.seguridad.aplicacion.puerto.NotificadorDeSeguridad;
import co.recuca.seguridad.dominio.CuentaAcceso;
import co.recuca.seguridad.dominio.TokenDeSesion;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

/**
 * Implementación real, parcial, del puerto de avisos de seguridad (DEC-156,
 * cerrado por DEC-163 para tres de los seis métodos).
 *
 * <h2>Qué se encamina a M14 y qué sigue pendiente</h2>
 *
 * <p>RF-USR-15 nombra tres eventos «dirigidos al administrador»: bloqueo de
 * cuenta ({@link #cuentaBloqueadaPorIntentos}), uso de la cuenta de respaldo
 * ({@link #cuentaDeRespaldoUsada}) y restablecimiento de credenciales
 * ({@link #credencialInicialEmitida}, CU-003 paso 10 y CU-130 paso 9 — las
 * dos son el administrador reemitiendo o emitiendo una credencial, no el
 * empleado recuperándola por sí mismo). Los tres se encaminan al
 * administrador principal, por dentro y por correo (FA-01, canal {@code
 * INTERNO_Y_CORREO}), aunque el canal de correo en sí siga siendo un
 * registro de traza ({@link CorreoDeNotificacionPorRegistro}: no hay
 * infraestructura de correo todavía).</p>
 *
 * <p>{@link #enlaceDeRecuperacion}, {@link #contrasenaModificada} y {@link
 * #cuentaDeshabilitadaPorRetiro} <b>siguen sin encaminarse</b>: ninguno es
 * uno de los tres eventos de RF-USR-15 —el enlace de recuperación, además,
 * lo recibe el propio titular, no el administrador, y es exactamente el dato
 * que no puede pasar por la bandeja interna del administrador—. Quedan como
 * registro de traza, sin cambio respecto de la implementación provisional.
 * </p>
 */
@Component
public class NotificadorPorNotificaciones implements NotificadorDeSeguridad {

    private static final Logger log = LoggerFactory.getLogger(NotificadorPorNotificaciones.class);

    private final GenerarNotificacionPorEvento generar;
    private final CuentaAccesoRepositorio cuentas;

    public NotificadorPorNotificaciones(GenerarNotificacionPorEvento generar, CuentaAccesoRepositorio cuentas) {
        this.generar = generar;
        this.cuentas = cuentas;
    }

    @Override
    public void cuentaBloqueadaPorIntentos(CuentaAcceso cuenta) {
        emitir("Cuenta bloqueada por intentos fallidos",
                "La cuenta " + cuenta.identificador().valor() + " quedó bloqueada por intentos fallidos "
                + "de inicio de sesión (RF-USR-15).");
    }

    @Override
    public void cuentaDeRespaldoUsada(CuentaAcceso cuenta) {
        emitir("Uso de la cuenta de respaldo",
                "La cuenta administradora de respaldo se usó para iniciar sesión (RF-USR-14, RF-USR-15).");
    }

    @Override
    public void credencialInicialEmitida(CuentaAcceso cuenta) {
        // La contraseña NUNCA viaja aquí (RF-USR-15, ver también el puerto): el
        // titular ya conoce su cédula, y el aviso solo confirma que ocurrió.
        emitir("Credencial reemitida", "Se emitió o reemitió la credencial de la cuenta "
                + cuenta.identificador().valor() + " (CU-003, CU-130, RF-USR-15).");
    }

    @Override
    public void enlaceDeRecuperacion(CuentaAcceso cuenta, TokenDeSesion token) {
        log.warn("PENDIENTE infraestructura de correo (CU-128, RF-USR-06) · Enlace de recuperación NO enviado "
               + "para {}. El token no se registra por seguridad.", cuenta);
    }

    @Override
    public void contrasenaModificada(CuentaAcceso cuenta) {
        log.warn("PENDIENTE infraestructura de correo (RF-USR-15) · Aviso no enviado: contraseña modificada de {}",
                cuenta);
    }

    @Override
    public void cuentaDeshabilitadaPorRetiro(CuentaAcceso cuenta, int sesionesCerradas) {
        log.warn("PENDIENTE infraestructura de correo (RF-USR-11) · Aviso no enviado: cuenta deshabilitada por "
               + "retiro {} ({} sesiones cerradas)", cuenta, sesionesCerradas);
    }

    private void emitir(String titulo, String descripcion) {
        Optional<CuentaAccesoId> administrador = cuentas.administradorPrincipal().flatMap(c -> c.id());
        if (administrador.isEmpty()) {
            log.warn("CU-119/RF-USR-15 · sin cuenta administradora principal: notificación de seguridad "
                   + "\"{}\" no emitida", titulo);
            return;
        }
        EventoNotificable evento = new EventoNotificable(TipoDeNotificacion.SEGURIDAD_DE_CUENTA,
                List.of(administrador.get()), titulo, descripcion, "cuenta_acceso", null,
                CanalDeNotificacion.INTERNO_Y_CORREO);
        generar.ejecutar(evento, ActorDeLaOperacion.SISTEMA);
    }
}
