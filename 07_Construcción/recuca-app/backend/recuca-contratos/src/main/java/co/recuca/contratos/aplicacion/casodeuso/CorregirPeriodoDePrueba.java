package co.recuca.contratos.aplicacion.casodeuso;

import co.recuca.compartido.auditoria.AccionAuditable;
import co.recuca.compartido.auditoria.AsientoAuditoria;
import co.recuca.compartido.auditoria.Auditor;
import co.recuca.compartido.auditoria.Instantanea;
import co.recuca.compartido.auditoria.OrigenDelCambio;
import co.recuca.compartido.auditoria.ResultadoDeLaAccion;
import co.recuca.compartido.dominio.GestorDeTransacciones;
import co.recuca.compartido.dominio.RecursoNoEncontrado;
import co.recuca.compartido.dominio.RegistroDeAvisosDeVencimiento;
import co.recuca.contratos.aplicacion.puerto.ActorDeLaOperacion;
import co.recuca.contratos.aplicacion.puerto.ContratoRepositorio;
import co.recuca.contratos.dominio.Contrato;
import co.recuca.contratos.dominio.ContratoId;

/**
 * Ampliación de CU-031/CU-032 · Corregir la duración del periodo de prueba de
 * un contrato, o retirarlo, sin tocar nada más del contrato. A pedido directo
 * de Sofía — mismo criterio exacto que {@code CorregirVencimientoDeDocumento}
 * (CU-029): el llamador reinicia los avisos ya emitidos sobre el valor
 * anterior, para que la próxima verificación programada los recalcule contra
 * el nuevo.
 */
public class CorregirPeriodoDePrueba {

    private static final String ENTIDAD_TIPO_AVISO = "PERIODO_DE_PRUEBA";

    private final ContratoRepositorio contratos;
    private final RegistroDeAvisosDeVencimiento avisos;
    private final Auditor auditor;
    private final GestorDeTransacciones transacciones;

    public CorregirPeriodoDePrueba(ContratoRepositorio contratos, RegistroDeAvisosDeVencimiento avisos,
                                   Auditor auditor, GestorDeTransacciones transacciones) {
        this.contratos = contratos;
        this.avisos = avisos;
        this.auditor = auditor;
        this.transacciones = transacciones;
    }

    public Contrato ejecutar(ContratoId id, Integer duracionNueva, String unidadNueva, ActorDeLaOperacion actor) {
        return transacciones.enTransaccion(() -> {
            Contrato contrato = contratos.porId(id).orElseThrow(() -> new RecursoNoEncontrado("El contrato no existe."));

            boolean indicadorAnterior = contrato.tienePeriodoDePrueba();
            Integer duracionAnterior = contrato.duracionPeriodoDePrueba().orElse(null);
            String unidadAnterior = contrato.unidadPeriodoDePrueba().orElse(null);

            // PERIODO_DE_PRUEBA_INCOHERENTE (dominio) y
            // PERIODO_DE_PRUEBA_MAS_LARGO_QUE_EL_CONTRATO ya los valida
            // Contrato.corregirPeriodoDePrueba.
            contrato.corregirPeriodoDePrueba(duracionNueva, unidadNueva);
            contrato = contratos.guardar(contrato);

            // Los avisos ya emitidos sobre el valor anterior dejan de ser
            // válidos: la próxima ejecución de VerificarPeriodosDePruebaPorVencer
            // los recalcula contra el nuevo valor (o no emite ninguno más, si
            // el periodo de prueba se retiró).
            avisos.reiniciarPara(ENTIDAD_TIPO_AVISO, contrato.id().orElseThrow().valor());

            auditar(contrato, actor, indicadorAnterior, duracionAnterior, unidadAnterior);
            return contrato;
        });
    }

    private void auditar(Contrato contrato, ActorDeLaOperacion actor, boolean indicadorAnterior,
                         Integer duracionAnterior, String unidadAnterior) {
        auditor.registrar(new AsientoAuditoria(
                AccionAuditable.PERIODO_DE_PRUEBA_CORREGIDO,
                ResultadoDeLaAccion.EXITOSO,
                "contrato",
                contrato.id().map(ContratoId::valor).orElse(null),
                actor.cuentaId(),
                actor.rol(),
                actor.conCuentaDeRespaldo(),
                contrato.empleadoId(),
                Instantanea.de()
                        .con("tienePeriodoDePrueba", indicadorAnterior)
                        .con("duracionPeriodoDePrueba", duracionAnterior)
                        .con("unidadPeriodoDePrueba", unidadAnterior)
                        .json(),
                Instantanea.de()
                        .con("tienePeriodoDePrueba", contrato.tienePeriodoDePrueba())
                        .con("duracionPeriodoDePrueba", contrato.duracionPeriodoDePrueba().orElse(null))
                        .con("unidadPeriodoDePrueba", contrato.unidadPeriodoDePrueba().orElse(null))
                        .json(),
                "Corrección del periodo de prueba de un contrato (ampliación de CU-031/CU-032)",
                OrigenDelCambio.ADMINISTRADOR,
                null,
                contrato.periodoLaboralId()));
    }
}
