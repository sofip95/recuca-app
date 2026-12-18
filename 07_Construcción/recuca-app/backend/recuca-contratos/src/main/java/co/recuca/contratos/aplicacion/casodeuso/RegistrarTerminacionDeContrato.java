package co.recuca.contratos.aplicacion.casodeuso;

import co.recuca.compartido.auditoria.AccionAuditable;
import co.recuca.compartido.auditoria.AsientoAuditoria;
import co.recuca.compartido.auditoria.Auditor;
import co.recuca.compartido.auditoria.Instantanea;
import co.recuca.compartido.auditoria.OrigenDelCambio;
import co.recuca.compartido.auditoria.ResultadoDeLaAccion;
import co.recuca.compartido.dominio.GestorDeTransacciones;
import co.recuca.compartido.dominio.RecursoNoEncontrado;
import co.recuca.compartido.dominio.Reloj;
import co.recuca.contratos.aplicacion.puerto.ActorDeLaOperacion;
import co.recuca.contratos.aplicacion.puerto.ContratoRepositorio;
import co.recuca.contratos.dominio.Contrato;
import co.recuca.contratos.dominio.ContratoId;
import co.recuca.contratos.dominio.MotivoTerminacion;

import java.time.LocalDate;

/**
 * CU-038 · Registrar terminación de contrato.
 *
 * <p>Trazabilidad: RF-CON-01, RF-CON-02, RN-03 (el contrato terminado no se
 * elimina ni se sobrescribe), RN-07, RN-11 (el empleado no cambia de
 * estado: terminar un contrato NO es retirar a la persona), RN-19.</p>
 *
 * <p>No es CU-032 (renovar: nace otro contrato en continuidad) ni CU-017
 * (retirar: termina el vínculo laboral entero). Terminar deja al empleado
 * activo y sin contrato vigente, un estado válido y explícitamente
 * permitido (FA-02).</p>
 */
public class RegistrarTerminacionDeContrato {

    private final ContratoRepositorio contratos;
    private final Auditor auditor;
    private final GestorDeTransacciones transacciones;
    private final Reloj reloj;

    public RegistrarTerminacionDeContrato(ContratoRepositorio contratos, Auditor auditor,
                                          GestorDeTransacciones transacciones, Reloj reloj) {
        this.contratos = contratos;
        this.auditor = auditor;
        this.transacciones = transacciones;
        this.reloj = reloj;
    }

    public Contrato ejecutar(ContratoId contratoId, LocalDate fechaEfectiva, MotivoTerminacion motivo,
                             ActorDeLaOperacion actor) {
        return transacciones.enTransaccion(() -> {
            Contrato contrato = contratos.porId(contratoId)
                    .orElseThrow(() -> new RecursoNoEncontrado("El contrato no existe."));

            EstadoAnterior estadoAnterior = new EstadoAnterior(contrato.estado().name());

            // FE-01 (sin contrato vigente), FE-02 (fecha anterior al inicio) y
            // el motivo reservado a RENOVACION/RETIRO_DEL_EMPLEADO y la fecha
            // futura (DEC-215) los valida el propio dominio.
            contrato.terminar(fechaEfectiva, motivo, reloj.hoy());
            contrato = contratos.guardar(contrato);

            auditar(contrato, estadoAnterior, actor);
            return contrato;
        });
    }

    private record EstadoAnterior(String estado) {}

    private void auditar(Contrato contrato, EstadoAnterior estadoAnterior, ActorDeLaOperacion actor) {
        auditor.registrar(new AsientoAuditoria(
                AccionAuditable.CONTRATO_TERMINADO,
                ResultadoDeLaAccion.EXITOSO,
                "contrato",
                contrato.id().map(ContratoId::valor).orElse(null),
                actor.cuentaId(),
                actor.rol(),
                actor.conCuentaDeRespaldo(),
                contrato.empleadoId(),
                Instantanea.de().con("estado", estadoAnterior.estado()).json(),
                Instantanea.de()
                        .con("estado", contrato.estado().name())
                        .con("motivoTerminacion", contrato.motivoTerminacion().map(MotivoTerminacion::name).orElse(null))
                        .con("fechaTerminacionEfectiva",
                                contrato.fechaTerminacionEfectiva().map(LocalDate::toString).orElse(null))
                        .json(),
                "Terminación de un contrato",
                OrigenDelCambio.ADMINISTRADOR,
                null,
                contrato.periodoLaboralId()));
    }
}
