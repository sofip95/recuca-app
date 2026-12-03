package co.recuca.documental.aplicacion.casodeuso;

import co.recuca.compartido.dominio.EmpleadoId;
import co.recuca.compartido.dominio.PeriodoLaboralId;
import co.recuca.documental.aplicacion.puerto.DocumentoEmpleadoRepositorio;
import co.recuca.documental.aplicacion.puerto.PeriodoLaboralVigenteDelEmpleado;
import co.recuca.documental.dominio.DocumentoEmpleado;
import co.recuca.documental.dominio.VersionDocumento;

import java.util.List;

/**
 * La ficha del administrador necesita ver los documentos de un empleado —
 * vigentes y retirados de la vista (CU-026, CU-028 FA-01, CU-029)— y ningún
 * CU numerado lo cubre por sí solo, del mismo modo que
 * {@code SolicitudesDeCargaEnCurso.misSolicitudes} tampoco tiene un CU propio
 * (DEC-159). Sin auditar: es un listado, no una consulta del contenido de
 * ningún documento (DEC-091, mismo criterio que {@code BuscarEmpleados}).
 */
public class ConsultarDocumentosDelEmpleado {

    private final DocumentoEmpleadoRepositorio documentos;
    private final PeriodoLaboralVigenteDelEmpleado periodoVigente;

    public ConsultarDocumentosDelEmpleado(DocumentoEmpleadoRepositorio documentos,
                                          PeriodoLaboralVigenteDelEmpleado periodoVigente) {
        this.documentos = documentos;
        this.periodoVigente = periodoVigente;
    }

    /** El documento con su versión vigente, la que la ficha muestra en cada fila. */
    public record ConVersionVigente(DocumentoEmpleado documento, VersionDocumento versionVigente) {}

    public List<ConVersionVigente> documentosDe(EmpleadoId empleadoId) {
        return periodoVigente.de(empleadoId).map(documentos::porPeriodo).orElseGet(List::of).stream()
                .map(d -> new ConVersionVigente(d,
                        documentos.versionVigenteDe(d.id().orElseThrow())
                                .orElseThrow(() -> new IllegalStateException(
                                        "Todo documento tiene al menos una versión (CU-021)."))))
                .toList();
    }

    /**
     * CU-018 paso 5 y FA-01 · los documentos de un vínculo del empleado,
     * normalmente uno cerrado (DEC-207). Un vínculo de otro empleado responde
     * vacío, no los de ese otro.
     */
    public List<ConVersionVigente> documentosDelPeriodo(EmpleadoId empleadoId, PeriodoLaboralId periodo) {
        return documentos.porPeriodo(periodo).stream()
                .filter(d -> d.empleadoId().equals(empleadoId))
                .map(d -> new ConVersionVigente(d,
                        documentos.versionVigenteDe(d.id().orElseThrow())
                                .orElseThrow(() -> new IllegalStateException(
                                        "Todo documento tiene al menos una versión (CU-021)."))))
                .toList();
    }
}
