package co.recuca.notificaciones.aplicacion.casodeuso;

import co.recuca.compartido.auditoria.AccionAuditable;
import co.recuca.compartido.auditoria.AsientoAuditoria;
import co.recuca.compartido.auditoria.Auditor;
import co.recuca.compartido.auditoria.Instantanea;
import co.recuca.compartido.auditoria.OrigenDelCambio;
import co.recuca.compartido.auditoria.ResultadoDeLaAccion;
import co.recuca.compartido.dominio.CuentaAccesoId;
import co.recuca.compartido.dominio.GestorDeTransacciones;
import co.recuca.compartido.dominio.Reloj;
import co.recuca.notificaciones.aplicacion.puerto.ActorDeLaOperacion;
import co.recuca.notificaciones.aplicacion.puerto.CorreoDeNotificacion;
import co.recuca.notificaciones.aplicacion.puerto.EstadoDeCuentaDestinataria;
import co.recuca.notificaciones.aplicacion.puerto.NotificacionRepositorio;
import co.recuca.notificaciones.dominio.CanalDeNotificacion;
import co.recuca.notificaciones.dominio.Notificacion;
import co.recuca.notificaciones.dominio.NotificacionId;
import co.recuca.notificaciones.dominio.TipoDeNotificacion;

import java.time.Instant;
import java.util.List;

/**
 * CU-119 · Generar notificación automática por evento.
 *
 * <p>Trazabilidad: RF-NOT-01 a RF-NOT-05, RF-NOT-07, RF-USR-15, RN-07,
 * RN-11, RN-18 (ningún evento de asistencia llega aquí porque M07 no figura
 * entre los productores de {@link EventoNotificable}), RN-19.</p>
 *
 * <h2>Subproceso «include», no un caso de uso con pantalla propia</h2>
 *
 * <p>M14 no decide qué notificar (nota transversal de M14.md): quien decide
 * el tipo, el destinatario y los datos es el módulo de origen. En este ciclo
 * los productores conectados son los que ya tenían un puerto «PENDIENTE M14»
 * a la espera —seguridad (M01), documentos (M03 CU-030) y contratos (M04
 * CU-037)—; el ciclo de solicitudes de M02/M03 y los futuros M05, M09 y M10
 * quedan para cuando se construyan (DEC-163).</p>
 *
 * <h2>Una transacción por destinatario, no una para todo el evento</h2>
 *
 * <p>FA-02 (varios destinatarios) genera una fila por cada uno; si el tercero
 * de cinco falla al guardarse, los dos primeros ya quedaron firmes y el
 * proceso sigue con el cuarto — mismo razonamiento de resiliencia que
 * {@code VerificarVencimientosDocumentales} (DEC-161): una alerta no emitida
 * es subsanable en la siguiente ejecución del proceso que la originó (FE-03);
 * deshacer lo ya guardado no lo sería.</p>
 */
public class GenerarNotificacionPorEvento {

    private final NotificacionRepositorio notificaciones;
    private final EstadoDeCuentaDestinataria cuentas;
    private final CorreoDeNotificacion correo;
    private final Auditor auditor;
    private final GestorDeTransacciones transacciones;
    private final Reloj reloj;

    public GenerarNotificacionPorEvento(NotificacionRepositorio notificaciones, EstadoDeCuentaDestinataria cuentas,
                                        CorreoDeNotificacion correo, Auditor auditor,
                                        GestorDeTransacciones transacciones, Reloj reloj) {
        this.notificaciones = notificaciones;
        this.cuentas = cuentas;
        this.correo = correo;
        this.auditor = auditor;
        this.transacciones = transacciones;
        this.reloj = reloj;
    }

    /**
     * @param destinatarios cuentas a las que se dirige el evento, ya resueltas por el llamador (paso 1)
     * @param canal {@code INTERNO_Y_CORREO} solo para los eventos de seguridad de FA-01 (RF-USR-15)
     */
    public record EventoNotificable(TipoDeNotificacion tipo, List<CuentaAccesoId> destinatarios, String titulo,
                                    String descripcion, String origenEntidadTipo, Long origenEntidadId,
                                    CanalDeNotificacion canal) {}

    public record Resultado(int generadas, int omitidasPorCuentaInhabilitada, int fallidas) {}

    public Resultado ejecutar(EventoNotificable evento, ActorDeLaOperacion actor) {
        int generadas = 0;
        int omitidas = 0;
        int fallidas = 0;

        for (CuentaAccesoId destinatario : evento.destinatarios()) {
            // FE-01, RN-11: sin cuenta habilitada no se emite (ni se guarda) nada.
            if (!cuentas.estaHabilitada(destinatario)) {
                omitidas++;
                registrarOmision(destinatario, evento, actor);
                continue;
            }
            try {
                generar(destinatario, evento, actor);
                generadas++;
            } catch (RuntimeException e) {
                fallidas++;
                registrarFallo(destinatario, evento, actor, e);
            }
        }

        return new Resultado(generadas, omitidas, fallidas);
    }

    private void generar(CuentaAccesoId destinatario, EventoNotificable evento, ActorDeLaOperacion actor) {
        Instant ahora = reloj.ahora();
        transacciones.enTransaccion(() -> {
            Notificacion nueva = Notificacion.nueva(destinatario, evento.tipo(), evento.titulo(),
                    evento.descripcion(), evento.origenEntidadTipo(), evento.origenEntidadId(), evento.canal(),
                    ahora);
            Notificacion guardada = notificaciones.guardar(nueva);
            auditarGenerada(guardada, actor);
            return null;
        });

        // FA-01, fuera de la transacción de escritura: el correo es un canal
        // adicional (RF-USR-15), y su fallo (FE-02) no debe deshacer la
        // notificación interna que ya quedó guardada y confirmada.
        if (evento.canal() == CanalDeNotificacion.INTERNO_Y_CORREO) {
            correo.enviar(destinatario, evento.titulo(), evento.descripcion());
        }
    }

    private void auditarGenerada(Notificacion notificacion, ActorDeLaOperacion actor) {
        auditor.registrar(new AsientoAuditoria(
                AccionAuditable.NOTIFICACION_GENERADA,
                ResultadoDeLaAccion.EXITOSO,
                "notificacion",
                notificacion.id().map(NotificacionId::valor).orElse(null),
                actor.cuentaId(),
                actor.rol(),
                actor.conCuentaDeRespaldo(),
                null,
                null,
                Instantanea.de()
                        .con("tipo", notificacion.tipo().name())
                        .con("destinatarioCuentaId", notificacion.destinatarioCuentaId().valor())
                        .con("canal", notificacion.canal().name())
                        .json(),
                "Notificación generada por evento (CU-119 paso 6)",
                OrigenDelCambio.SISTEMA,
                null));
    }

    private void registrarOmision(CuentaAccesoId destinatario, EventoNotificable evento, ActorDeLaOperacion actor) {
        auditor.registrar(new AsientoAuditoria(
                AccionAuditable.NOTIFICACION_FALLIDA,
                ResultadoDeLaAccion.FALLIDO,
                "notificacion",
                null,
                actor.cuentaId(),
                actor.rol(),
                actor.conCuentaDeRespaldo(),
                null,
                null,
                null,
                "Notificación no emitida: el destinatario " + destinatario + " no tiene cuenta habilitada "
                + "(CU-119 FE-01, tipo " + evento.tipo() + ").",
                OrigenDelCambio.SISTEMA,
                null));
    }

    private void registrarFallo(CuentaAccesoId destinatario, EventoNotificable evento, ActorDeLaOperacion actor,
                                RuntimeException e) {
        String detalle = e.getMessage() != null ? e.getMessage() : e.getClass().getSimpleName();
        auditor.registrar(new AsientoAuditoria(
                AccionAuditable.NOTIFICACION_FALLIDA,
                ResultadoDeLaAccion.FALLIDO,
                "notificacion",
                null,
                actor.cuentaId(),
                actor.rol(),
                actor.conCuentaDeRespaldo(),
                null,
                null,
                null,
                "Fallo al almacenar la notificación para " + destinatario + " (CU-119 FE-03, tipo "
                + evento.tipo() + "): " + detalle,
                OrigenDelCambio.SISTEMA,
                null));
    }
}
