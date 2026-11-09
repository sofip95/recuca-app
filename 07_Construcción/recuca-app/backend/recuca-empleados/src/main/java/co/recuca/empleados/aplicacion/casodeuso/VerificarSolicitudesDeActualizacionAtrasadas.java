package co.recuca.empleados.aplicacion.casodeuso;

import co.recuca.compartido.auditoria.AccionAuditable;
import co.recuca.compartido.auditoria.AsientoAuditoria;
import co.recuca.compartido.auditoria.Auditor;
import co.recuca.compartido.auditoria.Instantanea;
import co.recuca.compartido.auditoria.OrigenDelCambio;
import co.recuca.compartido.auditoria.ResultadoDeLaAccion;
import co.recuca.compartido.dominio.Reloj;
import co.recuca.compartido.dominio.RegistroDeAvisosDeVencimiento;
import co.recuca.empleados.aplicacion.puerto.ActorDeLaOperacion;
import co.recuca.empleados.aplicacion.puerto.NotificadorDeSolicitudes;
import co.recuca.empleados.aplicacion.puerto.SolicitudRepositorio;
import co.recuca.empleados.dominio.SolicitudDeActualizacion;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

/**
 * Ampliación de CU-013/CU-030 · verificar automáticamente solicitudes de
 * actualización de datos vigentes que el empleado lleva demasiado tiempo sin
 * atender.
 *
 * <p>Espejo exacto de {@code VerificarSolicitudesDeCargaAtrasadas} de M03,
 * aplicado a {@code ACTUALIZACION_DE_DATOS} (DEC-037, los dos tipos
 * comparten tabla pero son agregados distintos): misma razón de ser —el
 * empleado se notificaba una sola vez, al habilitarse la solicitud, y nada
 * volvía a avisarle si no actuaba— y mismo mecanismo (entidad de aviso
 * {@value #ENTIDAD_TIPO_AVISO}, V24).</p>
 *
 * <p>Sin filtro de empleado activo: {@code SolicitudesDeActualizacion}
 * cancela por retiro (RN-14) cualquier solicitud en curso, así que ninguna
 * fila {@code VIGENTE} puede pertenecer ya a un empleado retirado.</p>
 */
public class VerificarSolicitudesDeActualizacionAtrasadas {

    private static final String ENTIDAD_TIPO_AVISO = "SOLICITUD_HABILITACION";
    private static final short UMBRAL_DIAS = 8;

    private final SolicitudRepositorio solicitudes;
    private final RegistroDeAvisosDeVencimiento avisos;
    private final NotificadorDeSolicitudes notificador;
    private final Auditor auditor;
    private final Reloj reloj;

    public VerificarSolicitudesDeActualizacionAtrasadas(SolicitudRepositorio solicitudes,
                                                         RegistroDeAvisosDeVencimiento avisos,
                                                         NotificadorDeSolicitudes notificador, Auditor auditor,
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
        List<SolicitudDeActualizacion> candidatas = solicitudes.vigentes();

        int evaluadas = 0;
        int alertas = 0;
        int errores = 0;

        for (SolicitudDeActualizacion solicitud : candidatas) {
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
    private boolean procesar(SolicitudDeActualizacion solicitud, Instant ahora, ActorDeLaOperacion actor) {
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

    private void auditarAlerta(SolicitudDeActualizacion solicitud, ActorDeLaOperacion actor) {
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
                        .con("campos", String.join(",", solicitud.campos()))
                        .con("umbralDias", (int) UMBRAL_DIAS)
                        .json(),
                "Alerta de solicitud de actualización atrasada (CU-013/CU-030 ampliados)",
                OrigenDelCambio.SISTEMA,
                null,
                solicitud.periodoLaboralId()));
    }

    private void registrarFallo(SolicitudDeActualizacion solicitud, ActorDeLaOperacion actor, RuntimeException e) {
        String detalle = e.getMessage() != null ? e.getMessage() : e.getClass().getSimpleName();
        auditor.registrar(new AsientoAuditoria(
                AccionAuditable.PROCESO_PROGRAMADO_FALLIDO,
                ResultadoDeLaAccion.FALLIDO,
                "solicitud_habilitacion",
                solicitud.id().map(co.recuca.empleados.dominio.SolicitudId::valor).orElse(null),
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
                "Ejecución de la verificación de solicitudes de actualización atrasadas",
                OrigenDelCambio.SISTEMA,
                null));
    }
}
