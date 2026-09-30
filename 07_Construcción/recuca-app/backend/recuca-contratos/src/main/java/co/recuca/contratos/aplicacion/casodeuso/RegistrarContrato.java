package co.recuca.contratos.aplicacion.casodeuso;

import co.recuca.compartido.auditoria.AccionAuditable;
import co.recuca.compartido.auditoria.AsientoAuditoria;
import co.recuca.compartido.auditoria.Auditor;
import co.recuca.compartido.auditoria.Instantanea;
import co.recuca.compartido.auditoria.OrigenDelCambio;
import co.recuca.compartido.auditoria.ResultadoDeLaAccion;
import co.recuca.compartido.dominio.EmpleadoId;
import co.recuca.compartido.dominio.GestorDeTransacciones;
import co.recuca.compartido.dominio.PeriodoLaboralId;
import co.recuca.compartido.dominio.RecursoNoEncontrado;
import co.recuca.compartido.dominio.ReglaDeNegocioViolada;
import co.recuca.contratos.aplicacion.puerto.ActorDeLaOperacion;
import co.recuca.contratos.aplicacion.puerto.CargoDelCatalogo;
import co.recuca.contratos.aplicacion.puerto.ContratoRepositorio;
import co.recuca.contratos.aplicacion.puerto.PeriodoLaboralVigenteDelEmpleado;
import co.recuca.contratos.dominio.CargoId;
import co.recuca.contratos.dominio.Contrato;
import co.recuca.contratos.dominio.ContratoId;
import co.recuca.contratos.dominio.MotivoTerminacion;
import co.recuca.contratos.dominio.TipoContrato;

import java.time.LocalDate;

/**
 * CU-031 · Registrar contrato laboral.
 *
 * <p>Trazabilidad: RF-CON-01, RF-CON-05, RN-03 (el contrato se crea, nunca
 * sustituye a otro), RN-07, RN-11 (empleado activo), RN-13 (periodo laboral
 * vigente).</p>
 *
 * <p><b>FA-02 · contrato histórico, ya terminado, para migración de datos.</b>
 * Si llegan {@code motivoTerminacion} y {@code fechaTerminacionEfectiva}, el
 * contrato nace vigente ({@link Contrato#nuevo}) y se termina en el mismo acto
 * ({@link Contrato#terminar}), antes de guardarse: un solo INSERT con el
 * estado final, así que {@code ex_contrato_sin_traslape} (que solo mira los
 * vigentes) nunca lo ve pasar por VIGENTE. Reutiliza sin duplicar las mismas
 * reglas de CU-038 (motivo reservado, fecha no anterior al inicio).</p>
 */
public class RegistrarContrato {

    private final ContratoRepositorio contratos;
    private final PeriodoLaboralVigenteDelEmpleado periodoVigente;
    private final CargoDelCatalogo cargos;
    private final Auditor auditor;
    private final GestorDeTransacciones transacciones;

    public RegistrarContrato(ContratoRepositorio contratos, PeriodoLaboralVigenteDelEmpleado periodoVigente,
                             CargoDelCatalogo cargos, Auditor auditor, GestorDeTransacciones transacciones) {
        this.contratos = contratos;
        this.periodoVigente = periodoVigente;
        this.cargos = cargos;
        this.auditor = auditor;
        this.transacciones = transacciones;
    }

    public Contrato ejecutar(EmpleadoId empleadoId, TipoContrato tipo, CargoId cargoId, LocalDate fechaInicio,
                             LocalDate fechaTerminacion, MotivoTerminacion motivoTerminacion,
                             LocalDate fechaTerminacionEfectiva, ActorDeLaOperacion actor) {
        // CU-031 FE-03: precondición, fuera de la transacción de escritura.
        PeriodoLaboralId periodoLaboralId = periodoVigente.de(empleadoId).orElseThrow(
                () -> new ReglaDeNegocioViolada("EMPLEADO_NO_ACTIVO",
                        "No se admite registrar un contrato para un empleado retirado (CU-031 FE-03, RN-11)."));

        // RF-CON-05: el área se toma del cargo, antes de tocar el almacenamiento.
        String area = cargos.areaDependenciaDe(cargoId).orElseThrow(
                () -> new RecursoNoEncontrado("El cargo no existe."));

        if ((motivoTerminacion == null) != (fechaTerminacionEfectiva == null)) {
            throw new ReglaDeNegocioViolada("TERMINACION_INCOMPLETA",
                    "Para registrar un contrato histórico se necesitan el motivo y la fecha de terminación "
                    + "juntos (CU-031 FA-02).");
        }

        return transacciones.enTransaccion(() -> {
            // CU-031 FE-01 (traslape) lo rechaza ex_contrato_sin_traslape en la
            // base; DataIntegrityViolationException lo traduce el manejador.
            Contrato contrato = Contrato.nuevo(empleadoId, periodoLaboralId, tipo, cargoId, area, fechaInicio,
                    fechaTerminacion);
            if (motivoTerminacion != null) {
                // FA-02: nace y termina en el mismo acto, sin pasar por la base
                // como VIGENTE. Mismas reglas que CU-038 (motivo reservado,
                // fecha no anterior al inicio).
                contrato.terminar(fechaTerminacionEfectiva, motivoTerminacion);
            }
            contrato = contratos.guardar(contrato);
            auditar(contrato, actor);
            return contrato;
        });
    }

    private void auditar(Contrato contrato, ActorDeLaOperacion actor) {
        auditor.registrar(new AsientoAuditoria(
                AccionAuditable.CONTRATO_REGISTRADO,
                ResultadoDeLaAccion.EXITOSO,
                "contrato",
                contrato.id().map(ContratoId::valor).orElse(null),
                actor.cuentaId(),
                actor.rol(),
                actor.conCuentaDeRespaldo(),
                contrato.empleadoId(),
                null,
                Instantanea.de()
                        .con("tipo", contrato.tipo().name())
                        .con("cargoId", contrato.cargoId().valor())
                        .con("fechaInicio", contrato.fechaInicio().toString())
                        .con("fechaTerminacion", contrato.fechaTerminacion().map(LocalDate::toString).orElse(null))
                        .con("estado", contrato.estado().name())
                        .con("motivoTerminacion",
                                contrato.motivoTerminacion().map(MotivoTerminacion::name).orElse(null))
                        .con("fechaTerminacionEfectiva",
                                contrato.fechaTerminacionEfectiva().map(LocalDate::toString).orElse(null))
                        .json(),
                "Registro de un contrato laboral (CU-031)",
                OrigenDelCambio.ADMINISTRADOR,
                null,
                contrato.periodoLaboralId()));
    }
}
