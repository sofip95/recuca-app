package co.recuca.arranque.adaptador;

import co.recuca.capacitaciones.aplicacion.puerto.ActorDeLaOperacion;
import co.recuca.capacitaciones.aplicacion.puerto.AvisosDeCapacitacion;
import co.recuca.capacitaciones.aplicacion.puerto.EmpleadosParaCapacitaciones.Empleado;
import co.recuca.capacitaciones.dominio.ResultadoDeCorreo;
import co.recuca.capacitaciones.dominio.ResultadoDeNotificacion;
import co.recuca.capacitaciones.dominio.TipoDeConvocatoria;
import co.recuca.compartido.dominio.CuentaAccesoId;
import co.recuca.compartido.dominio.EmpleadoId;
import co.recuca.compartido.dominio.Reloj;
import co.recuca.notificaciones.aplicacion.casodeuso.GenerarNotificacionPorEvento;
import co.recuca.notificaciones.aplicacion.casodeuso.GenerarNotificacionPorEvento.EventoNotificable;
import co.recuca.notificaciones.dominio.CanalDeNotificacion;
import co.recuca.notificaciones.dominio.TipoDeNotificacion;
import co.recuca.seguridad.aplicacion.puerto.CuentaAccesoRepositorio;
import co.recuca.seguridad.dominio.CuentaAcceso;
import co.recuca.seguridad.dominio.EstadoCuenta;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * Los avisos de M09 (DEC-205): la convocatoria va por la bandeja interna de
 * M14 (CU-119, RF-NOT-05) y por correo con el QR incrustado (CU-074,
 * RF-CAP-05). Cada canal devuelve su propio resultado; ninguno lanza.
 *
 * <p>La notificación interna se emite a la cuenta del empleado. Sin cuenta
 * habilitada, SIN_CUENTA (RN-11): el empleado igual recibe el correo, porque
 * el buzón es el de su ficha y no depende de la cuenta.</p>
 */
@Component
public class AvisosDeCapacitacionPorNotificaciones implements AvisosDeCapacitacion {

    private static final Logger log = LoggerFactory.getLogger(AvisosDeCapacitacionPorNotificaciones.class);
    private static final Locale ES = Locale.forLanguageTag("es-CO");
    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("EEEE d 'de' MMMM 'de' yyyy", ES);
    private static final DateTimeFormatter HORA = DateTimeFormatter.ofPattern("HH:mm", ES);
    private static final String CID_QR = "qr-sesion";

    private final GenerarNotificacionPorEvento generar;
    private final CuentaAccesoRepositorio cuentas;
    private final ServidorDeCorreo correo;
    private final Reloj reloj;

    public AvisosDeCapacitacionPorNotificaciones(GenerarNotificacionPorEvento generar, CuentaAccesoRepositorio cuentas,
                                                 ServidorDeCorreo correo, Reloj reloj) {
        this.generar = generar;
        this.cuentas = cuentas;
        this.correo = correo;
        this.reloj = reloj;
    }

    @Override
    public ResultadoDeEnvio convocar(Empleado destinatario, DatosDeConvocatoria d) {
        String cuando = FECHA.format(d.fecha()) + ", de " + hora(d.ventanaInicio()) + " a " + hora(d.ventanaFin());
        String titulo = (d.tipo() == TipoDeConvocatoria.RECORDATORIO ? "Hoy: " : "Convocatoria: ") + d.actividad();
        String descripcion = "Sesión del " + cuando + ". Confirme su asistencia escaneando el QR que le llegó al "
                + "correo, o desde «Mis capacitaciones», dentro de ese horario.";

        ResultadoDeNotificacion notificacion = notificar(destinatario.id(), TipoDeNotificacion.ACTIVIDAD_PROGRAMADA,
                titulo, descripcion, "sesion_actividad", d.sesionId(), d.actor());

        if (!correo.configurado()) {
            return new ResultadoDeEnvio(notificacion, ResultadoDeCorreo.NO_CONFIGURADO,
                    "El sistema no tiene servidor de correo configurado.");
        }
        try {
            correo.enviar(destinatario.correo(), titulo + " · Recuca",
                    textoPlano(destinatario, d, cuando), html(destinatario, d, cuando),
                    new ServidorDeCorreo.Incrustada(CID_QR, d.qrPng()));
            return new ResultadoDeEnvio(notificacion, ResultadoDeCorreo.ENVIADO, null);
        } catch (RuntimeException e) {
            log.warn("CU-074 FE-02 · correo de convocatoria no enviado al empleado {}: {}", destinatario.id(),
                    e.getMessage());
            return new ResultadoDeEnvio(notificacion, ResultadoDeCorreo.FALLIDO, e.getMessage());
        }
    }

    @Override
    public void induccionPendiente(EmpleadoId empleado, long induccionId, String nombreInduccion,
                                   ActorDeLaOperacion actor) {
        notificar(empleado, TipoDeNotificacion.INDUCCION_PENDIENTE, "Inducción pendiente: " + nombreInduccion,
                "Tiene pendiente la inducción «" + nombreInduccion + "». Ábrala desde «Mis capacitaciones»: vea el "
                + "contenido y presente el examen.", "induccion", induccionId, actor);
    }

    @Override
    public void resultadoDeInduccion(long resultadoId, String empleado, String induccion, BigDecimal puntaje,
                                     Boolean apruebaMinimo, ActorDeLaOperacion actor) {
        Optional<CuentaAccesoId> admin = cuentas.administradorPrincipal().flatMap(CuentaAcceso::id);
        if (admin.isEmpty()) {
            log.warn("CU-082 paso 6 · sin cuenta administradora principal: resultado {} sin notificar", resultadoId);
            return;
        }
        String frenteAlMinimo = apruebaMinimo == null ? "" : apruebaMinimo ? " (alcanza el mínimo)" : " (por debajo del mínimo)";
        emitir(admin.get(), TipoDeNotificacion.RESULTADO_DE_INDUCCION, "Inducción presentada: " + empleado,
                empleado + " presentó la inducción «" + induccion + "» con " + puntaje + " puntos" + frenteAlMinimo + ".",
                "resultado_induccion", resultadoId, actor);
    }

    // ------------------------------------------------------------------

    private ResultadoDeNotificacion notificar(EmpleadoId empleado, TipoDeNotificacion tipo, String titulo,
                                              String descripcion, String entidad, long entidadId,
                                              ActorDeLaOperacion actor) {
        Optional<CuentaAcceso> cuenta = cuentas.porEmpleado(empleado);
        if (cuenta.isEmpty() || cuenta.get().estado() != EstadoCuenta.HABILITADA || cuenta.get().id().isEmpty()) {
            return ResultadoDeNotificacion.SIN_CUENTA;
        }
        return emitir(cuenta.get().id().get(), tipo, titulo, descripcion, entidad, entidadId, actor);
    }

    private ResultadoDeNotificacion emitir(CuentaAccesoId destinatario, TipoDeNotificacion tipo, String titulo,
                                           String descripcion, String entidad, long entidadId,
                                           ActorDeLaOperacion actor) {
        try {
            GenerarNotificacionPorEvento.Resultado r = generar.ejecutar(
                    new EventoNotificable(tipo, List.of(destinatario), titulo, descripcion, entidad, entidadId,
                            CanalDeNotificacion.INTERNO),
                    new co.recuca.notificaciones.aplicacion.puerto.ActorDeLaOperacion(actor.cuentaId(), actor.rol(),
                            actor.conCuentaDeRespaldo()));
            if (r.generadas() > 0) return ResultadoDeNotificacion.GENERADA;
            if (r.omitidasPorCuentaInhabilitada() > 0) return ResultadoDeNotificacion.SIN_CUENTA;
            return ResultadoDeNotificacion.FALLIDA;
        } catch (RuntimeException e) {
            log.warn("CU-119 · notificación de M09 no generada para la cuenta {}: {}", destinatario, e.getMessage());
            return ResultadoDeNotificacion.FALLIDA;
        }
    }

    private String hora(Instant instante) {
        return HORA.format(instante.atZone(reloj.zona()));
    }

    private static String textoPlano(Empleado e, DatosDeConvocatoria d, String cuando) {
        return "Hola, " + e.nombreCompleto() + ".\n\n"
                + (d.tipo() == TipoDeConvocatoria.RECORDATORIO ? "Le recordamos que hoy tiene la sesión de «"
                : "Está convocado a la sesión de «") + d.actividad() + "».\n"
                + "Cuándo: " + cuando + ".\n\n"
                + "Para confirmar su asistencia, escanee el código QR de este correo o abra este enlace dentro de "
                + "ese horario. Le pedirá iniciar sesión en Recuca: la asistencia queda a su nombre.\n"
                + d.enlace() + "\n\n"
                + "El enlace solo sirve con su propia sesión: reenviarlo no permite que otra persona confirme por "
                + "usted.\n";
    }

    private static String html(Empleado e, DatosDeConvocatoria d, String cuando) {
        String intro = d.tipo() == TipoDeConvocatoria.RECORDATORIO ? "Le recordamos que hoy tiene la sesión de"
                : "Está convocado a la sesión de";
        return """
                <div style="font-family:Arial,Helvetica,sans-serif;color:#1f2937;max-width:560px">
                  <p>Hola, %s.</p>
                  <p>%s <strong>%s</strong>.</p>
                  <p><strong>Cuándo:</strong> %s.</p>
                  <p>Para confirmar su asistencia, escanee este código con el teléfono dentro de ese horario. Le
                  pedirá iniciar sesión en Recuca: la asistencia queda a su nombre.</p>
                  <p><img src="cid:%s" alt="Código QR de la sesión" width="240" height="240"></p>
                  <p>O abra este enlace: <a href="%s">%s</a></p>
                  <p style="color:#6b7280;font-size:12px">El enlace solo sirve con su propia sesión: reenviarlo no
                  permite que otra persona confirme por usted.</p>
                </div>
                """.formatted(ServidorDeCorreo.html(e.nombreCompleto()), intro, ServidorDeCorreo.html(d.actividad()),
                ServidorDeCorreo.html(cuando), CID_QR, ServidorDeCorreo.html(d.enlace()),
                ServidorDeCorreo.html(d.enlace()));
    }
}
