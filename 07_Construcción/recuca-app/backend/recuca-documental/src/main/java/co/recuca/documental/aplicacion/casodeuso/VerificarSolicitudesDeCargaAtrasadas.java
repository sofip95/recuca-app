package co.recuca.documental.aplicacion.casodeuso;

import co.recuca.compartido.auditoria.AccionAuditable;
import co.recuca.compartido.auditoria.AsientoAuditoria;
import co.recuca.compartido.auditoria.Auditor;
import co.recuca.compartido.auditoria.Instantanea;
import co.recuca.compartido.auditoria.OrigenDelCambio;
import co.recuca.compartido.auditoria.ResultadoDeLaAccion;
import co.recuca.compartido.dominio.Reloj;
import co.recuca.compartido.dominio.RegistroDeAvisosDeVencimiento;
import co.recuca.documental.aplicacion.puerto.ActorDeLaOperacion;
import co.recuca.documental.aplicacion.puerto.NotificadorDeSolicitudesDeCarga;
import co.recuca.documental.aplicacion.puerto.SolicitudDeCargaRepositorio;
import co.recuca.documental.dominio.SolicitudDeCargaDeDocumento;
import co.recuca.documental.dominio.TipoDocumentoId;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

/**
 * Ampliación de CU-025/CU-030 · verificar automáticamente solicitudes de
 * carga vigentes que el empleado lleva demasiado tiempo sin atender.
 *
 * <p>A pedido directo de Sofía: hasta ahora el empleado se notificaba una
 * sola vez, al habilitarse la solicitud (CU-022 paso 5); si no cargaba el
 * documento, nada volvía a avisarle. Mismo mecanismo y mismo patrón que
 * {@link VerificarVencimientosDocumentales} (CU-030), aplicado aquí a «cuánto
 * lleva vigente sin atender» en vez de «cuánto falta para vencer» — por eso
 * reutiliza {@link RegistroDeAvisosDeVencimiento} con un literal de entidad
 * nuevo ({@value #ENTIDAD_TIPO_AVISO}, V24) en vez de uno de los cuatro que ya
 * existían.</p>
 *
 * <h2>Sin {@link co.recuca.compartido.dominio.GestorDeTransacciones}, mismo motivo que CU-030</h2>
 *
 * <p>Cada aviso se confirma por su cuenta con {@link RegistroDeAvisosDeVencimiento
 * #intentarEmitir}, idempotente sobre {@code uq_aviso_emitido}: si el proceso
 * se cae a mitad de camino, la siguiente ejecución no repite lo ya emitido ni
 * pierde lo que falta.</p>
 *
 * <h2>Sin filtro de empleado activo, a diferencia de CU-030</h2>
 *
 * <p>{@code VerificarVencimientosDocumentales} excluye empleados retirados
 * porque un documento vencido sobrevive al retiro (RN-19). Una solicitud no:
 * {@code SolicitudesDeCargaPorRetiro} la cancela en el momento del retiro
 * (RN-14), así que ninguna fila {@code VIGENTE} puede pertenecer ya a un
 * empleado retirado — el filtro sería un código muerto.</p>
 */
public class VerificarSolicitudesDeCargaAtrasadas {

    private static final String ENTIDAD_TIPO_AVISO = "SOLICITUD_HABILITACION";
    private static final short UMBRAL_DIAS = 8;

    private final SolicitudDeCargaRepositorio solicitudes;
    private final RegistroDeAvisosDeVencimiento avisos;
    private final NotificadorDeSolicitudesDeCarga notificador;
    private final Auditor auditor;
    private final Reloj reloj;

    public VerificarSolicitudesDeCargaAtrasadas(SolicitudDeCargaRepositorio solicitudes,
                                                RegistroDeAvisosDeVencimiento avisos,
                                                NotificadorDeSolicitudesDeCarga notificador, Auditor auditor,
                                                Reloj reloj) {
        this.solicitudes = solicitudes;
        this.avisos = avisos;
        this.notificador = notificador;
        this.auditor = auditor;
        this.reloj = reloj;
    }

    public record Resultado(int solicitudesEvaluadas, int alertasEmitidas, int solicitudesConError) {}

    public Resultado ejecutar(ActorDeLaOperacion actor) {
        Instant ahora = reloj.ahora();
        List<SolicitudDeCargaDeDocumento> candidatas = solicitudes.vigentes();

        int evaluadas = 0;
        int alertas = 0;
        int errores = 0;

        for (SolicitudDeCargaDeDocumento solicitud : candidatas) {
            evaluadas++;
            try {
                if (procesar(solicitud, ahora, actor)) {
                    alertas++;
                }
            } catch (RuntimeException e) {
                errores++;
                registrarFallo(solicitud, actor, e);
            }
        }

        auditarEjecucion(actor, evaluadas, alertas, errores);
        return new Resultado(evaluadas, alertas, errores);
    }

    /** @return si se emitió una alerta nueva para esta solicitud. */
    private boolean procesar(SolicitudDeCargaDeDocumento solicitud, Instant ahora, ActorDeLaOperacion actor) {
        long diasVigente = Duration.between(solicitud.vigenteDesde(), ahora).toDays();
        if (diasVigente < UMBRAL_DIAS) {
            return false;
        }
        long solicitudId = solicitud.id().orElseThrow().valor();
        boolean esNuevo = avisos.intentarEmitir(ENTIDAD_TIPO_AVISO, solicitudId, UMBRAL_DIAS, "DIAS_CALENDARIO");
        if (esNuevo) {
            notificador.recordatorioDePendiente(solicitud);
            auditarAlerta(solicitud, actor);
        }
        return esNuevo;
    }

    private void auditarAlerta(SolicitudDeCargaDeDocumento solicitud, ActorDeLaOperacion actor) {
        auditor.registrar(new AsientoAuditoria(
                AccionAuditable.ALERTA_EMITIDA,
                ResultadoDeLaAccion.EXITOSO,
                "solicitud_habilitacion",
                solicitud.id().orElseThrow().valor(),
                actor.cuentaId(),
                actor.rol(),
                actor.conCuentaDeRespaldo(),
                solicitud.empleadoId(),
                null,
                Instantanea.de()
                        .con("tipoDocumentoId", solicitud.tipoDocumentoId().map(TipoDocumentoId::valor).orElse(null))
                        .con("nombreDocumento", solicitud.nombreDocumento().orElse(null))
                        .con("umbralDias", (int) UMBRAL_DIAS)
                        .json(),
                "Alerta de solicitud de carga atrasada (CU-025/CU-030 ampliados)",
                OrigenDelCambio.SISTEMA,
                null,
                solicitud.periodoLaboralId()));
    }

    private void registrarFallo(SolicitudDeCargaDeDocumento solicitud, ActorDeLaOperacion actor, RuntimeException e) {
        String detalle = e.getMessage() != null ? e.getMessage() : e.getClass().getSimpleName();
        auditor.registrar(new AsientoAuditoria(
                AccionAuditable.PROCESO_PROGRAMADO_FALLIDO,
                ResultadoDeLaAccion.FALLIDO,
                "solicitud_habilitacion",
                solicitud.id().map(co.recuca.documental.dominio.SolicitudDeCargaId::valor).orElse(null),
                actor.cuentaId(),
                actor.rol(),
                actor.conCuentaDeRespaldo(),
                solicitud.empleadoId(),
                null,
                null,
                "Fallo al verificar la solicitud atrasada: " + detalle,
                OrigenDelCambio.SISTEMA,
                null,
                solicitud.periodoLaboralId()));
    }

    private void auditarEjecucion(ActorDeLaOperacion actor, int evaluadas, int alertas, int errores) {
        auditor.registrar(new AsientoAuditoria(
                AccionAuditable.VERIFICACION_DE_VENCIMIENTOS_EJECUTADA,
                errores == 0 ? ResultadoDeLaAccion.EXITOSO : ResultadoDeLaAccion.FALLIDO,
                "solicitud_habilitacion",
                null,
                actor.cuentaId(),
                actor.rol(),
                actor.conCuentaDeRespaldo(),
                null,
                null,
                Instantanea.de()
                        .con("solicitudesEvaluadas", evaluadas)
                        .con("alertasEmitidas", alertas)
                        .con("solicitudesConError", errores)
                        .json(),
                "Ejecución de la verificación de solicitudes de carga atrasadas",
                OrigenDelCambio.SISTEMA,
                null));
    }
}
