package co.recuca.contratos.aplicacion.casodeuso;

import co.recuca.compartido.auditoria.AccionAuditable;
import co.recuca.compartido.auditoria.AsientoAuditoria;
import co.recuca.compartido.auditoria.Auditor;
import co.recuca.compartido.auditoria.Instantanea;
import co.recuca.compartido.auditoria.OrigenDelCambio;
import co.recuca.compartido.auditoria.ResultadoDeLaAccion;
import co.recuca.compartido.dominio.ConfiguracionDeAnticipacion;
import co.recuca.compartido.dominio.HitosDeAnticipacion;
import co.recuca.compartido.dominio.Reloj;
import co.recuca.compartido.dominio.RegistroDeAvisosDeVencimiento;
import co.recuca.contratos.aplicacion.puerto.ActorDeLaOperacion;
import co.recuca.contratos.aplicacion.puerto.ContratoRepositorio;
import co.recuca.contratos.aplicacion.puerto.NotificadorContractual;
import co.recuca.contratos.aplicacion.puerto.PeriodoLaboralVigenteDelEmpleado;
import co.recuca.contratos.dominio.Contrato;
import co.recuca.contratos.dominio.ContratoId;

import java.time.LocalDate;
import java.util.List;

/**
 * CU-037 · Detectar contratos próximos a vencer.
 *
 * <p>Trazabilidad: RF-CON-03, RF-NOT-01, RF-NOT-07, RN-04 y RN-11 (solo
 * empleados activos), RN-07, RN-13, RN-18 (esta alerta no se suprime junto
 * con las de asistencia).</p>
 *
 * <p>Mismo mecanismo que {@code VerificarVencimientosDocumentales} (CU-030,
 * M03) —«el mismo mecanismo aplicado a objetos distintos», en palabras del
 * propio análisis— sobre el mismo motor compartido: {@link
 * HitosDeAnticipacion} para los tres hitos y su aritmética, {@link
 * RegistroDeAvisosDeVencimiento} para no duplicar ni perder avisos. Sin
 * {@link co.recuca.compartido.dominio.GestorDeTransacciones}, por el mismo
 * motivo que CU-030: cada aviso se confirma por su cuenta, para que FE-02
 * (fallo a mitad de camino) no pierda el trabajo ya hecho.</p>
 */
public class VerificarVencimientosDeContratos {

    private static final String ENTIDAD_TIPO_AVISO = "CONTRATO";

    private final ContratoRepositorio contratos;
    private final PeriodoLaboralVigenteDelEmpleado periodoVigente;
    private final RegistroDeAvisosDeVencimiento avisos;
    private final ConfiguracionDeAnticipacion anticipacion;
    private final NotificadorContractual notificador;
    private final Auditor auditor;
    private final Reloj reloj;

    public VerificarVencimientosDeContratos(ContratoRepositorio contratos,
                                            PeriodoLaboralVigenteDelEmpleado periodoVigente,
                                            RegistroDeAvisosDeVencimiento avisos,
                                            ConfiguracionDeAnticipacion anticipacion, NotificadorContractual notificador,
                                            Auditor auditor, Reloj reloj) {
        this.contratos = contratos;
        this.periodoVigente = periodoVigente;
        this.avisos = avisos;
        this.anticipacion = anticipacion;
        this.notificador = notificador;
        this.auditor = auditor;
        this.reloj = reloj;
    }

    public record Resultado(int contratosEvaluados, int alertasEmitidas, int contratosConError) {}

    public Resultado ejecutar(ActorDeLaOperacion actor) {
        LocalDate hoy = reloj.hoy();
        List<Contrato> candidatos = contratos.vigentesConVencimiento();

        int evaluados = 0;
        int alertas = 0;
        int errores = 0;

        for (Contrato contrato : candidatos) {
            // FA-02, RN-11, RN-13: excluye empleados retirados y contratos de
            // un periodo laboral que ya no es el vigente.
            if (!perteneceAUnEmpleadoActivo(contrato)) {
                continue;
            }
            evaluados++;
            try {
                alertas += procesarContrato(contrato, hoy, actor);
            } catch (RuntimeException e) {
                errores++;
                registrarFallo(contrato, actor, e);
            }
        }

        auditarEjecucion(actor, evaluados, alertas, errores);
        return new Resultado(evaluados, alertas, errores);
    }

    private boolean perteneceAUnEmpleadoActivo(Contrato contrato) {
        return periodoVigente.de(contrato.empleadoId())
                .map(vigente -> vigente.equals(contrato.periodoLaboralId()))
                .orElse(false);
    }

    private int procesarContrato(Contrato contrato, LocalDate hoy, ActorDeLaOperacion actor) {
        // FA-01: sin fecha de terminación no llega aquí —vigentesConVencimiento
        // ya filtra por tieneVencimiento—, pero se trata como «nada que
        // evaluar» si de todos modos viniera nula, nunca como error.
        LocalDate terminacion = contrato.fechaTerminacion().orElse(null);
        if (terminacion == null) {
            return 0;
        }

        long contratoId = contrato.id().orElseThrow().valor();
        int emitidas = 0;
        for (HitosDeAnticipacion.Hito hito : anticipacion.vigentes()) {
            LocalDate fechaHito = hito.fecha(terminacion);
            if (fechaHito.isAfter(hoy)) {
                continue;
            }
            boolean esNuevo = avisos.intentarEmitir(ENTIDAD_TIPO_AVISO, contratoId, hito.cantidad(), hito.unidad());
            if (esNuevo) {
                notificador.vencimientoProximo(contrato, hito.cantidad(), hito.unidad());
                auditarAlerta(contrato, hito, actor);
                emitidas++;
            }
        }
        return emitidas;
    }

    private void auditarAlerta(Contrato contrato, HitosDeAnticipacion.Hito hito, ActorDeLaOperacion actor) {
        auditor.registrar(new AsientoAuditoria(
                AccionAuditable.ALERTA_EMITIDA,
                ResultadoDeLaAccion.EXITOSO,
                "contrato",
                contrato.id().map(ContratoId::valor).orElse(null),
                actor.cuentaId(),
                actor.rol(),
                actor.conCuentaDeRespaldo(),
                contrato.empleadoId(),
                null,
                Instantanea.de()
                        .con("hitoCantidad", (int) hito.cantidad())
                        .con("hitoUnidad", hito.unidad())
                        .con("fechaTerminacion", contrato.fechaTerminacion().map(LocalDate::toString).orElse(null))
                        .json(),
                "Alerta de vencimiento próximo de un contrato (CU-037, RF-NOT-07)",
                OrigenDelCambio.SISTEMA,
                null,
                contrato.periodoLaboralId()));
    }

    private void registrarFallo(Contrato contrato, ActorDeLaOperacion actor, RuntimeException e) {
        String detalle = e.getMessage() != null ? e.getMessage() : e.getClass().getSimpleName();
        notificador.fallaEnLaVerificacion(contrato, detalle);
        auditor.registrar(new AsientoAuditoria(
                AccionAuditable.PROCESO_PROGRAMADO_FALLIDO,
                ResultadoDeLaAccion.FALLIDO,
                "contrato",
                contrato.id().map(ContratoId::valor).orElse(null),
                actor.cuentaId(),
                actor.rol(),
                actor.conCuentaDeRespaldo(),
                contrato.empleadoId(),
                null,
                null,
                "Fallo al verificar el vencimiento (CU-037 FE-02): " + detalle,
                OrigenDelCambio.SISTEMA,
                null,
                contrato.periodoLaboralId()));
    }

    private void auditarEjecucion(ActorDeLaOperacion actor, int evaluados, int alertas, int errores) {
        auditor.registrar(new AsientoAuditoria(
                AccionAuditable.VERIFICACION_DE_VENCIMIENTOS_EJECUTADA,
                errores == 0 ? ResultadoDeLaAccion.EXITOSO : ResultadoDeLaAccion.FALLIDO,
                "contrato",
                null,
                actor.cuentaId(),
                actor.rol(),
                actor.conCuentaDeRespaldo(),
                null,
                null,
                Instantanea.de()
                        .con("contratosEvaluados", evaluados)
                        .con("alertasEmitidas", alertas)
                        .con("contratosConError", errores)
                        .json(),
                "Ejecución del proceso de verificación de vencimientos de contratos (CU-037 paso 6)",
                OrigenDelCambio.SISTEMA,
                null));
    }
}
