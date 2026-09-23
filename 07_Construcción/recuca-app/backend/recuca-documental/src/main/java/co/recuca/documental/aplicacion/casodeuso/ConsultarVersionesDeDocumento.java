package co.recuca.documental.aplicacion.casodeuso;

import co.recuca.compartido.auditoria.AccionAuditable;
import co.recuca.compartido.auditoria.AsientoAuditoria;
import co.recuca.compartido.auditoria.Auditor;
import co.recuca.compartido.auditoria.Instantanea;
import co.recuca.compartido.auditoria.OrigenDelCambio;
import co.recuca.compartido.auditoria.ResultadoDeLaAccion;
import co.recuca.compartido.dominio.AlmacenDeArchivos;
import co.recuca.compartido.dominio.RecursoNoEncontrado;
import co.recuca.documental.aplicacion.puerto.ActorDeLaOperacion;
import co.recuca.documental.aplicacion.puerto.DocumentoEmpleadoRepositorio;
import co.recuca.documental.dominio.DocumentoEmpleado;
import co.recuca.documental.dominio.DocumentoId;
import co.recuca.documental.dominio.VersionDocumento;
import co.recuca.documental.dominio.VersionDocumentoId;

import java.util.List;

/**
 * CU-028 · Consultar versiones históricas de un documento.
 *
 * <p>Trazabilidad: RF-DOC-06, RN-19 (las versiones se conservan
 * indefinidamente; el historial es de solo lectura). Actor administrador
 * únicamente (control de acceso en el controlador, {@code @PreAuthorize}):
 * a diferencia de {@link ConsultarDocumentosPropios}, aquí no hay alcance
 * que limitar por empleado ni por periodo — FA-01 dice explícitamente que
 * incluye también los documentos retirados de la vista.</p>
 */
public class ConsultarVersionesDeDocumento {

    private final DocumentoEmpleadoRepositorio documentos;
    private final AlmacenDeArchivos almacen;
    private final Auditor auditor;

    public ConsultarVersionesDeDocumento(DocumentoEmpleadoRepositorio documentos, AlmacenDeArchivos almacen,
                                         Auditor auditor) {
        this.documentos = documentos;
        this.almacen = almacen;
        this.auditor = auditor;
    }

    /** El documento, para mostrar su clasificación junto a la lista de versiones (paso 2). */
    public DocumentoEmpleado documentoDe(DocumentoId id) {
        return documentos.porId(id).orElseThrow(() -> new RecursoNoEncontrado("El documento no existe."));
    }

    /** CU-028 paso 2 · sin auditar: es un listado, no una consulta del contenido (DEC-091). */
    public List<VersionDocumento> versiones(DocumentoId id) {
        documentoDe(id);
        return documentos.versionesDe(id);
    }

    public record Descarga(DocumentoEmpleado documento, VersionDocumento version, byte[] contenido) {}

    /** CU-028 pasos 3 y 4 · visualizar o descargar una versión concreta, la vigente o una histórica. */
    public Descarga descargarVersion(DocumentoId id, int numero, ActorDeLaOperacion actor) {
        DocumentoEmpleado documento = documentoDe(id);
        VersionDocumento version = documentos.versionesDe(id).stream()
                .filter(v -> v.numero() == numero)
                .findFirst()
                .orElseThrow(() -> new RecursoNoEncontrado("Esa versión del documento no existe."));
        byte[] contenido = almacen.leer(version.archivo().ruta());

        auditor.registrar(new AsientoAuditoria(
                AccionAuditable.VERSION_CONSULTADA,
                ResultadoDeLaAccion.EXITOSO,
                "version_documento",
                version.id().map(VersionDocumentoId::valor).orElse(null),
                actor.cuentaId(),
                actor.rol(),
                actor.conCuentaDeRespaldo(),
                documento.empleadoId(),
                null,
                Instantanea.de()
                        .con("documentoEmpleadoId", documento.id().orElseThrow().valor())
                        .con("numeroVersion", version.numero())
                        .json(),
                "Consulta de una versión histórica de un documento (CU-028)",
                OrigenDelCambio.ADMINISTRADOR,
                null,
                documento.periodoLaboralId()));

        return new Descarga(documento, version, contenido);
    }
}
