package co.recuca.documental.aplicacion.casodeuso;

import co.recuca.compartido.auditoria.AccionAuditable;
import co.recuca.compartido.auditoria.AsientoAuditoria;
import co.recuca.compartido.auditoria.Auditor;
import co.recuca.compartido.auditoria.Instantanea;
import co.recuca.compartido.auditoria.OrigenDelCambio;
import co.recuca.compartido.auditoria.ResultadoDeLaAccion;
import co.recuca.compartido.dominio.GestorDeTransacciones;
import co.recuca.compartido.dominio.RecursoNoEncontrado;
import co.recuca.compartido.dominio.ReglaDeNegocioViolada;
import co.recuca.compartido.dominio.RegistroDeAvisosDeVencimiento;
import co.recuca.documental.aplicacion.puerto.ActorDeLaOperacion;
import co.recuca.documental.aplicacion.puerto.DocumentoEmpleadoRepositorio;
import co.recuca.documental.dominio.DocumentoEmpleado;
import co.recuca.documental.dominio.DocumentoId;
import co.recuca.documental.dominio.EstadoDelDocumento;

import java.time.LocalDate;

/**
 * CU-029 · Corregir la fecha de vencimiento de un documento.
 *
 * <p>Trazabilidad: RF-DOC-08, RN-07 (conserva el valor anterior y el nuevo),
 * RN-19 (el archivo y sus versiones no se tocan). Corrige únicamente el
 * indicador y la fecha de vencimiento — sustituir el archivo es una carga
 * nueva (CU-021 FA-01), no este caso de uso.</p>
 *
 * <p><b>FE-02, fecha anterior a la actual.</b> Igual que CU-021 FE-02: el
 * sistema advierte y pide confirmación, sin bloquear. Es una advertencia de
 * interfaz sobre un dato que el cliente ya tiene (la fecha elegida y la de
 * hoy); este caso de uso no lleva parámetro ni rama para ella.</p>
 */
public class CorregirVencimientoDeDocumento {

    private static final String ENTIDAD_TIPO_AVISO = "DOCUMENTO";

    private final DocumentoEmpleadoRepositorio documentos;
    private final RegistroDeAvisosDeVencimiento avisos;
    private final Auditor auditor;
    private final GestorDeTransacciones transacciones;

    public CorregirVencimientoDeDocumento(DocumentoEmpleadoRepositorio documentos,
                                          RegistroDeAvisosDeVencimiento avisos, Auditor auditor,
                                          GestorDeTransacciones transacciones) {
        this.documentos = documentos;
        this.avisos = avisos;
        this.auditor = auditor;
        this.transacciones = transacciones;
    }

    public DocumentoEmpleado ejecutar(DocumentoId id, boolean tieneVencimiento, LocalDate fechaVencimiento,
                                      ActorDeLaOperacion actor) {
        return transacciones.enTransaccion(() -> {
            DocumentoEmpleado documento = documentos.porId(id)
                    .orElseThrow(() -> new RecursoNoEncontrado("El documento no existe."));

            // Precondición CU-029: «el documento existe y está en la vista activa».
            if (documento.estado() == EstadoDelDocumento.RETIRADO_DE_VISTA) {
                throw new ReglaDeNegocioViolada("DOCUMENTO_RETIRADO_DE_VISTA",
                        "No se puede corregir el vencimiento de un documento retirado de la vista activa.");
            }

            boolean indicadorAnterior = documento.tieneVencimiento();
            LocalDate fechaAnterior = documento.fechaVencimiento().orElse(null);

            // VENCIMIENTO_INCOHERENTE si el indicador queda marcado sin fecha (FE-01, dominio).
            documento.corregirVencimiento(tieneVencimiento, fechaVencimiento);
            documento = documentos.guardar(documento);

            // Paso 6: los avisos ya emitidos sobre el valor anterior dejan de ser
            // válidos. CU-030 (pendiente) los recalculará contra el nuevo valor;
            // FA-01 (documento vuelto permanente) también pasa por aquí, porque
            // «cancelar las alertas pendientes» es exactamente reiniciar este
            // registro sin que quede ninguna fecha sobre la que recalcular.
            avisos.reiniciarPara(ENTIDAD_TIPO_AVISO, documento.id().orElseThrow().valor());

            auditar(documento, actor, indicadorAnterior, fechaAnterior);
            return documento;
        });
    }

    private void auditar(DocumentoEmpleado documento, ActorDeLaOperacion actor,
                         boolean indicadorAnterior, LocalDate fechaAnterior) {
        auditor.registrar(new AsientoAuditoria(
                AccionAuditable.VENCIMIENTO_CORREGIDO,
                ResultadoDeLaAccion.EXITOSO,
                "documento_empleado",
                documento.id().map(DocumentoId::valor).orElse(null),
                actor.cuentaId(),
                actor.rol(),
                actor.conCuentaDeRespaldo(),
                documento.empleadoId(),
                Instantanea.de()
                        .con("tieneVencimiento", indicadorAnterior)
                        .con("fechaVencimiento", fechaAnterior == null ? null : fechaAnterior.toString())
                        .json(),
                Instantanea.de()
                        .con("tieneVencimiento", documento.tieneVencimiento())
                        .con("fechaVencimiento", documento.fechaVencimiento().map(LocalDate::toString).orElse(null))
                        .json(),
                "Corrección del vencimiento de un documento (CU-029)",
                OrigenDelCambio.ADMINISTRADOR,
                null,
                documento.periodoLaboralId()));
    }
}
