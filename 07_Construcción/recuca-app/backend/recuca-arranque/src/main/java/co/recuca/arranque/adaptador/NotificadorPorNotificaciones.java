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
import org.springframework.beans.factory.annotation.Value;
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
 * <p><b>Desde DEC-205</b> los tres siguientes salen por correo real
 * ({@link ServidorDeCorreo}), no por la bandeja: el enlace de recuperación y el
 * aviso de contraseña modificada al buzón del titular (CU-128 pasos 4 y 9,
 * CU-129 paso 8), y la deshabilitación por retiro al administrador principal
 * (CU-004 paso 5). Sin servidor configurado siguen quedando en la traza. Lo
 * que sigue es el texto anterior a DEC-205, que explica por qué no van por la
 * bandeja:</p>
 *
 * <p>{@link #enlaceDeRecuperacion}, {@link #contrasenaModificada} y {@link
 * #cuentaDeshabilitadaPorRetiro} <b>no se encaminaban</b>: ninguno es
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
    private final ServidorDeCorreo correo;
    private final String urlPublica;

    public NotificadorPorNotificaciones(GenerarNotificacionPorEvento generar, CuentaAccesoRepositorio cuentas,
                                        ServidorDeCorreo correo,
                                        @Value("${recuca.web.url-publica:http://localhost:4200}") String urlPublica) {
        this.generar = generar;
        this.cuentas = cuentas;
        this.correo = correo;
        String base = urlPublica == null || urlPublica.isBlank() ? "http://localhost:4200" : urlPublica.strip();
        this.urlPublica = base.endsWith("/") ? base.substring(0, base.length() - 1) : base;
    }

    @Override
    public void cuentaBloqueadaPorIntentos(CuentaAcceso cuenta) {
        emitir("Cuenta bloqueada por intentos fallidos",
                "La cuenta " + cuenta.identificador().valor() + " quedó bloqueada por intentos fallidos "
                + "de inicio de sesión. Se desbloquea sola a los 15 minutos.");
    }

    @Override
    public void cuentaDeRespaldoUsada(CuentaAcceso cuenta) {
        emitir("Uso de la cuenta de respaldo",
                "Alguien inició sesión con la cuenta administradora de respaldo. Si no fue usted, revise la "
                + "auditoría y cambie las contraseñas de las cuentas administradoras.");
    }

    /**
     * CU-003 paso 10 y CU-130 paso 9. Al administrador, por la bandeja (y el
     * correo de RF-USR-15). Al titular, desde DEC-205, por correo: su usuario,
     * que la contraseña inicial es su número de documento, que vence y que debe
     * cambiarla al primer ingreso. <b>La contraseña NUNCA viaja</b> (ver el
     * puerto): el titular ya conoce su cédula. Devuelve si el correo al titular
     * salió; nunca lanza por el correo.
     */
    @Override
    public boolean credencialInicialEmitida(CuentaAcceso cuenta) {
        emitir("Credencial emitida", "Se creó o se restableció el acceso de la cuenta "
                + cuenta.identificador().valor() + ". La contraseña inicial es el número de documento del titular.");

        String usuario = cuenta.identificador().valor();
        String vence = cuenta.credencialInicial()
                .map(c -> java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy")
                        .format(c.caducaEl().atZone(java.time.ZoneId.of("America/Bogota"))))
                .orElse(null);
        String acceso = urlPublica + "/acceso";
        String datos = "Hola.\n\nSe creó o se restableció su acceso a Recuca.\n\n"
                + "Usuario: " + usuario + "\n"
                + "Contraseña inicial: su número de documento de identidad, sin puntos ni espacios. "
                + "Por seguridad no se escribe en este correo.\n"
                + (vence == null ? "" : "Esa contraseña inicial vence el " + vence + ".\n")
                + "Al ingresar por primera vez, el sistema le pedirá cambiarla.";
        String cierre = "Si usted no esperaba este correo, avise al área de Talento Humano.";
        String texto = datos + "\n\nIngrese en: " + acceso + "\n\n" + cierre;
        String html = ServidorDeCorreo.parrafos(datos) + ServidorDeCorreo.boton(acceso, "Ingresar a Recuca")
                + ServidorDeCorreo.parrafos(cierre);
        if (!correo.configurado()) {
            log.warn("Sin servidor de correo (RECUCA_SMTP_HOST) · CU-003/CU-130 · aviso de credencial NO enviado "
                   + "al titular {}", cuenta);
            return false;
        }
        try {
            correo.enviar(usuario, "Su acceso a Recuca", texto, html, null);
            return true;
        } catch (RuntimeException e) {
            log.warn("CU-003/CU-130 · el correo de credencial al titular {} falló: {}", cuenta, e.getMessage());
            return false;
        }
    }

    /**
     * CU-128 paso 4 · el enlace va SOLO al buzón del titular, nunca a la
     * bandeja de nadie. Si no sale (sin servidor o rechazo), se lanza para que
     * {@code RecuperarContrasena} registre el fallo (FE-04); el mensaje al
     * usuario no cambia y el token caduca solo. El token no va a la traza.
     */
    @Override
    public void enlaceDeRecuperacion(CuentaAcceso cuenta, TokenDeSesion token) {
        String enlace = urlPublica + "/acceso/restablecer?token="
                + java.net.URLEncoder.encode(token.valor(), java.nio.charset.StandardCharsets.UTF_8);
        String intro = "Hola.\n\nRecibimos una solicitud para recuperar la contraseña de su cuenta de Recuca.\n\n"
                + "Para elegir una contraseña nueva, abra este enlace. Sirve una sola vez y vence en 30 minutos.";
        String cierre = "Si usted no lo pidió, ignore este correo: su contraseña no cambia.";
        String texto = intro + "\n" + enlace + "\n\n" + cierre;
        String html = ServidorDeCorreo.parrafos(intro) + ServidorDeCorreo.boton(enlace, "Restablecer mi contraseña")
                + ServidorDeCorreo.parrafos(cierre);
        if (!correo.configurado()) {
            log.warn("Sin servidor de correo (RECUCA_SMTP_HOST) · CU-128 · enlace de recuperación NO enviado para {}. "
                   + "El token no se registra por seguridad.", cuenta);
        }
        correo.enviar(cuenta.identificador().valor(), "Recuperación de contraseña · Recuca", texto, html, null);
    }

    /** CU-128 paso 9 y CU-129 paso 8 · aviso al titular. Nunca lanza: la contraseña ya cambió. */
    @Override
    public void contrasenaModificada(CuentaAcceso cuenta) {
        String texto = "Hola.\n\nLa contraseña de su cuenta de Recuca acaba de cambiar.\n\nSi no fue usted, avise de "
                + "inmediato al área de Talento Humano.";
        enviarSinLanzar(cuenta.identificador().valor(), "Su contraseña cambió · Recuca", texto,
                "RF-USR-15 · aviso de contraseña modificada de " + cuenta);
    }

    /** CU-004 paso 5 · el resultado de la deshabilitación, al administrador principal. */
    @Override
    public void cuentaDeshabilitadaPorRetiro(CuentaAcceso cuenta, int sesionesCerradas) {
        Optional<String> admin = cuentas.administradorPrincipal().map(c -> c.identificador().valor());
        if (admin.isEmpty()) {
            log.warn("CU-004 paso 5 · sin cuenta administradora principal: aviso de deshabilitación no enviado");
            return;
        }
        String texto = "La cuenta " + cuenta.identificador().valor() + " quedó deshabilitada por el retiro del "
                + "empleado. Sesiones abiertas que se cerraron: " + sesionesCerradas + ".";
        enviarSinLanzar(admin.get(), "Cuenta deshabilitada por retiro · Recuca", texto,
                "CU-004 paso 5 · aviso de deshabilitación de " + cuenta);
    }

    private void enviarSinLanzar(String para, String asunto, String texto, String paraLaTraza) {
        if (!correo.configurado()) {
            log.warn("Sin servidor de correo (RECUCA_SMTP_HOST) · {} NO enviado", paraLaTraza);
            return;
        }
        try {
            correo.enviar(para, asunto, texto, ServidorDeCorreo.parrafos(texto), null);
        } catch (RuntimeException e) {
            log.warn("{} · el correo falló: {}", paraLaTraza, e.getMessage());
        }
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
