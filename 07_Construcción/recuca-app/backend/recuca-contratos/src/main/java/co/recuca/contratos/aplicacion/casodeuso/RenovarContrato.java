package co.recuca.contratos.aplicacion.casodeuso;

import co.recuca.compartido.auditoria.AccionAuditable;
import co.recuca.compartido.auditoria.AsientoAuditoria;
import co.recuca.compartido.auditoria.Auditor;
import co.recuca.compartido.auditoria.Instantanea;
import co.recuca.compartido.auditoria.OrigenDelCambio;
import co.recuca.compartido.auditoria.ResultadoDeLaAccion;
import co.recuca.compartido.dominio.GestorDeTransacciones;
import co.recuca.compartido.dominio.RecursoNoEncontrado;
import co.recuca.contratos.aplicacion.puerto.ActorDeLaOperacion;
import co.recuca.contratos.aplicacion.puerto.CargoDelCatalogo;
import co.recuca.contratos.aplicacion.puerto.ContratoRepositorio;
import co.recuca.contratos.dominio.CargoId;
import co.recuca.contratos.dominio.Contrato;
import co.recuca.contratos.dominio.ContratoId;
import co.recuca.contratos.dominio.TipoContrato;

import java.time.LocalDate;

/**
 * CU-032 · Renovar contrato.
 *
 * <p>Trazabilidad: RF-CON-02, RN-03 (el contrato anterior no se elimina ni
 * se sobrescribe), RN-07, RN-11, RN-19.</p>
 *
 * <h2>La fecha efectiva de terminación del contrato anterior</h2>
 *
 * <p>El contrato anterior pasa a {@code TERMINADO_POR_RENOVACION}, y {@code
 * ck_contrato_terminacion} exige que todo estado no vigente tenga una fecha
 * de terminación efectiva. Se usa la fecha de inicio del contrato nuevo: es
 * el punto en el que la continuidad del vínculo pasa de uno a otro, y es el
 * único valor que el paso 4 del caso de uso ya obliga a comparar contra la
 * terminación pactada del anterior. No es una fecha que el administrador
 * diligencie aparte.</p>
 */
public class RenovarContrato {

    private final ContratoRepositorio contratos;
    private final CargoDelCatalogo cargos;
    private final Auditor auditor;
    private final GestorDeTransacciones transacciones;

    public RenovarContrato(ContratoRepositorio contratos, CargoDelCatalogo cargos, Auditor auditor,
                           GestorDeTransacciones transacciones) {
        this.contratos = contratos;
        this.cargos = cargos;
        this.auditor = auditor;
        this.transacciones = transacciones;
    }

    public Contrato ejecutar(ContratoId contratoVigenteId, TipoContrato tipoNuevo, CargoId cargoNuevoId,
                             LocalDate fechaInicioNueva, LocalDate fechaTerminacionNueva, ActorDeLaOperacion actor) {
        String areaNueva = cargos.areaDependenciaDe(cargoNuevoId).orElseThrow(
                () -> new RecursoNoEncontrado("El cargo no existe."));

        return transacciones.enTransaccion(() -> {
            Contrato anterior = contratos.porId(contratoVigenteId)
                    .orElseThrow(() -> new RecursoNoEncontrado("El contrato no existe."));

            // FE-01 (sin contrato vigente) y FE-02 (fechas traslapadas) los
            // valida el propio dominio.
            Contrato nuevo = anterior.renovarComoNuevo(tipoNuevo, cargoNuevoId, areaNueva, fechaInicioNueva,
                    fechaTerminacionNueva, fechaInicioNueva);

            anterior = contratos.guardar(anterior);
            // ex_contrato_sin_traslape ya no compara contra `anterior`: dejó de
            // estar VIGENTE en la línea de arriba, dentro de esta misma
            // transacción, antes de que este INSERT se ejecute.
            nuevo = contratos.guardar(nuevo);

            auditar(anterior, nuevo, actor);
            return nuevo;
        });
    }

    private void auditar(Contrato anterior, Contrato nuevo, ActorDeLaOperacion actor) {
        auditor.registrar(new AsientoAuditoria(
                AccionAuditable.CONTRATO_RENOVADO,
                ResultadoDeLaAccion.EXITOSO,
                "contrato",
                nuevo.id().map(ContratoId::valor).orElse(null),
                actor.cuentaId(),
                actor.rol(),
                actor.conCuentaDeRespaldo(),
                nuevo.empleadoId(),
                Instantanea.de()
                        .con("contratoAnteriorId", anterior.id().orElseThrow().valor())
                        .json(),
                Instantanea.de()
                        .con("tipo", nuevo.tipo().name())
                        .con("cargoId", nuevo.cargoId().valor())
                        .con("fechaInicio", nuevo.fechaInicio().toString())
                        .con("fechaTerminacion", nuevo.fechaTerminacion().map(LocalDate::toString).orElse(null))
                        .json(),
                "Renovación de contrato (CU-032)",
                OrigenDelCambio.ADMINISTRADOR,
                null,
                nuevo.periodoLaboralId()));
    }
}
