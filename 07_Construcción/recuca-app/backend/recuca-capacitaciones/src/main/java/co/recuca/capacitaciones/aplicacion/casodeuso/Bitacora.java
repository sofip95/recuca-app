package co.recuca.capacitaciones.aplicacion.casodeuso;

import co.recuca.capacitaciones.aplicacion.puerto.ActorDeLaOperacion;
import co.recuca.compartido.auditoria.AccionAuditable;
import co.recuca.compartido.auditoria.AsientoAuditoria;
import co.recuca.compartido.auditoria.Auditor;
import co.recuca.compartido.auditoria.OrigenDelCambio;
import co.recuca.compartido.auditoria.ResultadoDeLaAccion;
import co.recuca.compartido.dominio.EmpleadoId;
import co.recuca.compartido.dominio.PeriodoLaboralId;

/**
 * Los asientos de M09 tienen todos la misma forma (RN-07, Anexo H): este
 * auxiliar evita repetir los catorce argumentos en cada caso de uso.
 *
 * <p>El origen es ADMINISTRADOR cuando actúa una cuenta administradora,
 * SISTEMA cuando actúa la tarea programada y nulo cuando actúa el propio
 * empleado (confirmar asistencia, responder el quiz, presentar la
 * inducción): {@code EMPLEADO_BAJO_SOLICITUD} es del ciclo de solicitudes de
 * M02/M03 y no describe estos hechos.</p>
 */
final class Bitacora {

    private final Auditor auditor;

    Bitacora(Auditor auditor) {
        this.auditor = auditor;
    }

    void registrar(AccionAuditable accion, String entidadTipo, Long entidadId, ActorDeLaOperacion actor,
                   EmpleadoId empleado, PeriodoLaboralId periodo, String valorNuevo, String motivo) {
        registrar(accion, ResultadoDeLaAccion.EXITOSO, entidadTipo, entidadId, actor, empleado, periodo, valorNuevo,
                motivo);
    }

    void registrar(AccionAuditable accion, ResultadoDeLaAccion resultado, String entidadTipo, Long entidadId,
                   ActorDeLaOperacion actor, EmpleadoId empleado, PeriodoLaboralId periodo, String valorNuevo,
                   String motivo) {
        auditor.registrar(new AsientoAuditoria(accion, resultado, entidadTipo, entidadId, actor.cuentaId(),
                actor.rol(), actor.conCuentaDeRespaldo(), empleado, null, valorNuevo, motivo, origen(actor),
                null, periodo));
    }

    static OrigenDelCambio origen(ActorDeLaOperacion actor) {
        if (actor.cuentaId() == null) return OrigenDelCambio.SISTEMA;
        return "ADMINISTRADOR".equals(actor.rol()) ? OrigenDelCambio.ADMINISTRADOR : null;
    }
}
