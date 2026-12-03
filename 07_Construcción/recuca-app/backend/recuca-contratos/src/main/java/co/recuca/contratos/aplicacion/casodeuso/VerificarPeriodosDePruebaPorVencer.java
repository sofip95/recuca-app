package co.recuca.contratos.aplicacion.casodeuso;

import co.recuca.compartido.auditoria.AccionAuditable;
import co.recuca.compartido.auditoria.AsientoAuditoria;
import co.recuca.compartido.auditoria.Auditor;
import co.recuca.compartido.auditoria.Instantanea;
import co.recuca.compartido.auditoria.OrigenDelCambio;
import co.recuca.compartido.auditoria.ResultadoDeLaAccion;
import co.recuca.compartido.dominio.ConfiguracionDeAnticipacion;
import co.recuca.compartido.dominio.HitosDeAnticipacion;
import co.recuca.compartido.dominio.HitosDeAnticipacion.Hito;
import co.recuca.compartido.dominio.Reloj;
import co.recuca.compartido.dominio.RegistroDeAvisosDeVencimiento;
import co.recuca.contratos.aplicacion.puerto.ActorDeLaOperacion;
import co.recuca.contratos.aplicacion.puerto.ContratoRepositorio;
import co.recuca.contratos.aplicacion.puerto.NotificadorContractual;
import co.recuca.contratos.aplicacion.puerto.PeriodoLaboralVigenteDelEmpleado;
import co.recuca.contratos.dominio.Contrato;
import co.recuca.contratos.dominio.ContratoId;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Ampliación de CU-037 · Detectar periodos de prueba próximos a vencer, o que
 * se cumplen hoy. A pedido directo de Sofía.
 *
 * <p>Mismo mecanismo exacto que {@link VerificarVencimientosDeContratos}
 * (mismos puertos compartidos: {@link HitosDeAnticipacion}, {@link
 * RegistroDeAvisosDeVencimiento}), con una sola diferencia: además de los
 * tres hitos de anticipación globales (1 mes, 15 días, 8 días antes, RF-NOT-07),
 * también evalúa un cuarto hito sintético de «0 días antes» — el día exacto
 * en que el periodo de prueba se cumple —, para que el administrador decida
 * si confirma o termina al empleado. Ese cuarto hito es propio de este caso
 * de uso, no de {@link ConfiguracionDeAnticipacion} (CU-121): esa
 * configuración es «anticipación», nunca cero, y sigue sirviendo sin cambios
 * a documentos y contratos.</p>
 *
 * <p>Literal de entidad propio, {@code "PERIODO_DE_PRUEBA"} (V25): el mismo
 * contrato puede tener, a la vez, un vencimiento de fin de contrato (literal
 * {@code "CONTRATO"}) y un vencimiento de periodo de prueba — dos fechas
 * distintas del mismo {@code contratoId}, que no pueden compartir entrada en
 * {@code aviso_vencimiento_emitido} sin confundirse.</p>
 *
 * <p>Sin filtro de empleado activo explícito aparte del que ya impone {@link
 * PeriodoLaboralVigenteDelEmpleado}, mismo motivo que {@code
 * VerificarVencimientosDeContratos}: RN-11/RN-13.</p>
 */
public class VerificarPeriodosDePruebaPorVencer {

    private static final String ENTIDAD_TIPO_AVISO = "PERIODO_DE_PRUEBA";
    private static final Hito HITO_DEL_DIA = new Hito((short) 0, "DIAS_CALENDARIO");

    private final ContratoRepositorio contratos;
    private final PeriodoLaboralVigenteDelEmpleado periodoVigente;
    private final RegistroDeAvisosDeVencimiento avisos;
    private final ConfiguracionDeAnticipacion anticipacion;
    private final NotificadorContractual notificador;
    private final Auditor auditor;
    private final Reloj reloj;

    public VerificarPeriodosDePruebaPorVencer(ContratoRepositorio contratos,
                                              PeriodoLaboralVigenteDelEmpleado periodoVigente,
                                              RegistroDeAvisosDeVencimiento avisos,
                                              ConfiguracionDeAnticipacion anticipacion,
                                              NotificadorContractual notificador, Auditor auditor, Reloj reloj) {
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
        List<Contrato> candidatos = contratos.vigentesConPeriodoDePrueba();

        int evaluados = 0;
        int alertas = 0;
        int errores = 0;

        for (Contrato contrato : candidatos) {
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
        LocalDate finPeriodoDePrueba = contrato.fechaFinPeriodoDePrueba().orElse(null);
        if (finPeriodoDePrueba == null) {
            return 0;
        }

        long contratoId = contrato.id().orElseThrow().valor();
        int emitidas = 0;
        for (Hito hito : hitosAEvaluar()) {
            LocalDate fechaHito = hito.fecha(finPeriodoDePrueba);
            if (fechaHito.isAfter(hoy)) {
                continue;
            }
            boolean esNuevo = avisos.intentarEmitir(ENTIDAD_TIPO_AVISO, contratoId, hito.cantidad(), hito.unidad());
            if (esNuevo) {
                notificador.periodoDePruebaPorVencer(contrato, hito.cantidad(), hito.unidad());
                auditarAlerta(contrato, hito, actor);
                emitidas++;
            }
        }
        return emitidas;
    }

    /** Los tres hitos globales de anticipación, más el del día exacto en que se cumple (a pedido de Sofía). */
    private List<Hito> hitosAEvaluar() {
        List<Hito> hitos = new ArrayList<>(anticipacion.vigentes());
        hitos.add(HITO_DEL_DIA);
        return hitos;
    }

    private void auditarAlerta(Contrato contrato, Hito hito, ActorDeLaOperacion actor) {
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
                        .con("fechaFinPeriodoDePrueba", contrato.fechaFinPeriodoDePrueba().map(LocalDate::toString).orElse(null))
                        .json(),
                "Alerta de periodo de prueba próximo a vencer (ampliación de CU-037)",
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
                "Fallo al verificar el periodo de prueba (ampliación de CU-037): " + detalle,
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
                "Ejecución de la verificación de periodos de prueba por vencer (ampliación de CU-037)",
                OrigenDelCambio.SISTEMA,
                null));
    }
}
