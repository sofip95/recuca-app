package co.recuca.documental.aplicacion.casodeuso;

import co.recuca.compartido.auditoria.AccionAuditable;
import co.recuca.compartido.auditoria.AsientoAuditoria;
import co.recuca.compartido.auditoria.Auditor;
import co.recuca.compartido.auditoria.Instantanea;
import co.recuca.compartido.auditoria.OrigenDelCambio;
import co.recuca.compartido.auditoria.ResultadoDeLaAccion;
import co.recuca.compartido.dominio.AlmacenDeArchivos;
import co.recuca.compartido.dominio.EmpleadoId;
import co.recuca.compartido.dominio.PeriodoLaboralId;
import co.recuca.compartido.dominio.RecursoNoEncontrado;
import co.recuca.documental.aplicacion.puerto.ActorDeLaOperacion;
import co.recuca.documental.aplicacion.puerto.DocumentoEmpleadoRepositorio;
import co.recuca.documental.aplicacion.puerto.PeriodoLaboralVigenteDelEmpleado;
import co.recuca.documental.dominio.DocumentoEmpleado;
import co.recuca.documental.dominio.DocumentoId;
import co.recuca.documental.dominio.TipoDocumentoId;
import co.recuca.documental.dominio.VersionDocumento;

import java.util.List;

/**
 * CU-027 · Consultar y descargar documentos propios.
 *
 * <p>Trazabilidad: RF-EMP-03, RF-DOC-04, RN-05 (consulta y descarga, nunca
 * eliminación), RN-07, RN-13 (el periodo vigente, no los archivados).</p>
 *
 * <h2>Alcance de la visibilidad, comprobado aquí y no en el controlador</h2>
 *
 * <p>A diferencia de la titularidad de una solicitud (DEC-159, CU-023), este
 * endpoint solo lo llama el propio empleado sobre sí mismo —no lo comparte
 * con una ruta de administrador que necesite distinguir el rol— así que no
 * hay dos llamadores que obliguen a resolver el control de acceso en el
 * borde. La comprobación completa —el documento es del empleado, sigue
 * {@code VIGENTE} y pertenece a su periodo laboral actual (RN-13, tras un
 * reingreso)— vive en {@link #descargar} porque las tres partes son la misma
 * idea: «esto es lo que CU-027 paso 2 le muestra». Cualquiera que falle se
 * trata igual (FE-01): {@link RecursoNoEncontrado}, sin distinguir para quien
 * pregunta si el identificador pertenece a otro empleado, está retirado, o no
 * existe.</p>
 */
public class ConsultarDocumentosPropios {

    private final DocumentoEmpleadoRepositorio documentos;
    private final PeriodoLaboralVigenteDelEmpleado periodoVigente;
    private final AlmacenDeArchivos almacen;
    private final Auditor auditor;

    public ConsultarDocumentosPropios(DocumentoEmpleadoRepositorio documentos,
                                      PeriodoLaboralVigenteDelEmpleado periodoVigente,
                                      AlmacenDeArchivos almacen, Auditor auditor) {
        this.documentos = documentos;
        this.periodoVigente = periodoVigente;
        this.almacen = almacen;
        this.auditor = auditor;
    }

    /** CU-027 paso 2 · sin solicitud vigente ni periodo, la lista es simplemente vacía (FE-02). */
    public List<DocumentoEmpleado> misDocumentos(EmpleadoId empleadoId) {
        return periodoVigente.de(empleadoId)
                .map(documentos::porPeriodo)
                .orElseGet(List::of)
                .stream()
                .filter(DocumentoEmpleado::estaVigente)
                .toList();
    }

    public record Descarga(DocumentoEmpleado documento, VersionDocumento version, byte[] contenido) {}

    /** CU-027 pasos 3 y 4. */
    public Descarga descargar(EmpleadoId empleadoId, DocumentoId documentoId, ActorDeLaOperacion actor) {
        DocumentoEmpleado documento = documentoVisible(empleadoId, documentoId);
        VersionDocumento version = documentos.versionVigenteDe(documentoId)
                .orElseThrow(() -> new IllegalStateException(
                        "Un documento vigente siempre tiene una versión vigente (INV-DOC-02)."));
        byte[] contenido = almacen.leer(version.archivo().ruta());

        auditor.registrar(new AsientoAuditoria(
                AccionAuditable.DOCUMENTO_DESCARGADO,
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
                        .json(),
                "Descarga de un documento propio (CU-027)",
                // null y no uno de los tres valores de OrigenDelCambio: ninguno
                // describe «el empleado consultando lo suyo, sin mediar una
                // solicitud» — no es ADMINISTRADOR, no es EMPLEADO_BAJO_SOLICITUD
                // (RN-02 es sobre escrituras que una solicitud habilitó, no sobre
                // esta lectura) y no es SISTEMA. `actor.rol()` ya deja constancia
                // de quién fue.
                null,
                null,
                documento.periodoLaboralId()));

        return new Descarga(documento, version, contenido);
    }

    private DocumentoEmpleado documentoVisible(EmpleadoId empleadoId, DocumentoId documentoId) {
        PeriodoLaboralId periodo = periodoVigente.de(empleadoId).orElse(null);
        if (periodo == null) {
            throw new RecursoNoEncontrado("El documento no existe.");
        }
        DocumentoEmpleado documento = documentos.porId(documentoId)
                .orElseThrow(() -> new RecursoNoEncontrado("El documento no existe."));
        boolean visible = documento.empleadoId().equals(empleadoId)
                && documento.estaVigente()
                && documento.periodoLaboralId().equals(periodo);
        if (!visible) {
            throw new RecursoNoEncontrado("El documento no existe.");
        }
        return documento;
    }
}
