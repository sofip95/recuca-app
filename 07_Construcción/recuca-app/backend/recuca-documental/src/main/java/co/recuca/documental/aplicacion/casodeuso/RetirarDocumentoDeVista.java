package co.recuca.documental.aplicacion.casodeuso;

import co.recuca.compartido.auditoria.AccionAuditable;
import co.recuca.compartido.auditoria.AsientoAuditoria;
import co.recuca.compartido.auditoria.Auditor;
import co.recuca.compartido.auditoria.Instantanea;
import co.recuca.compartido.auditoria.OrigenDelCambio;
import co.recuca.compartido.auditoria.ResultadoDeLaAccion;
import co.recuca.compartido.dominio.GestorDeTransacciones;
import co.recuca.compartido.dominio.RecursoNoEncontrado;
import co.recuca.documental.aplicacion.puerto.ActorDeLaOperacion;
import co.recuca.documental.aplicacion.puerto.DocumentoEmpleadoRepositorio;
import co.recuca.documental.dominio.DocumentoEmpleado;
import co.recuca.documental.dominio.DocumentoId;
import co.recuca.documental.dominio.TipoDocumentoId;

/**
 * CU-026 · Retirar documento de la vista activa.
 *
 * <p>Trazabilidad: RF-DOC-04, RN-05 (solo el administrador; el empleado nunca
 * elimina), RN-07, RN-19 (eliminación lógica: el archivo, sus versiones y su
 * auditoría se conservan).</p>
 *
 * <p><b>FE-01, documento obligatorio.</b> El sistema «advierte y solicita
 * confirmación adicional, sin impedir la operación»: es una advertencia sobre
 * un dato que el frontend ya tiene —la obligatoriedad del tipo, del catálogo
 * de CU-020— y no cambia en nada lo que este caso de uso ejecuta. No hay
 * parámetro ni rama para ello aquí, mismo criterio que CU-021 FE-02 (fecha de
 * vencimiento vencida): la confirmación vive en la interfaz.</p>
 */
public class RetirarDocumentoDeVista {

    private final DocumentoEmpleadoRepositorio documentos;
    private final Auditor auditor;
    private final GestorDeTransacciones transacciones;

    public RetirarDocumentoDeVista(DocumentoEmpleadoRepositorio documentos, Auditor auditor,
                                   GestorDeTransacciones transacciones) {
        this.documentos = documentos;
        this.auditor = auditor;
        this.transacciones = transacciones;
    }

    public DocumentoEmpleado ejecutar(DocumentoId id, String motivo, ActorDeLaOperacion actor) {
        return transacciones.enTransaccion(() -> {
            DocumentoEmpleado documento = documentos.porId(id)
                    .orElseThrow(() -> new RecursoNoEncontrado("El documento no existe."));

            // DOCUMENTO_YA_RETIRADO si ya estaba retirado (dominio, DocumentoEmpleado.retirarDeVista).
            documento.retirarDeVista(motivo);
            documento = documentos.guardar(documento);

            auditar(documento, actor);
            return documento;
        });
    }

    private void auditar(DocumentoEmpleado documento, ActorDeLaOperacion actor) {
        auditor.registrar(new AsientoAuditoria(
                AccionAuditable.DOCUMENTO_RETIRADO_DE_VISTA,
                ResultadoDeLaAccion.EXITOSO,
                "documento_empleado",
                documento.id().map(DocumentoId::valor).orElse(null),
                actor.cuentaId(),
                actor.rol(),
                actor.conCuentaDeRespaldo(),
                documento.empleadoId(),
                null,
                Instantanea.de()
                        .con("tipoDocumentoId", documento.tipoDocumentoId().map(TipoDocumentoId::valor).orElse(null))
                        .con("nombre", documento.nombre())
                        .json(),
                documento.motivoRetiro().orElse(null),
                OrigenDelCambio.ADMINISTRADOR,
                null,
                documento.periodoLaboralId()));
    }
}
