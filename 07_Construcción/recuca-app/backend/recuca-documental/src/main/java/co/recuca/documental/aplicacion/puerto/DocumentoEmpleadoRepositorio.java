package co.recuca.documental.aplicacion.puerto;

import co.recuca.compartido.dominio.PeriodoLaboralId;
import co.recuca.documental.dominio.DocumentoEmpleado;
import co.recuca.documental.dominio.DocumentoId;
import co.recuca.documental.dominio.TipoDocumentoId;
import co.recuca.documental.dominio.VersionDocumento;

import java.util.Optional;

/**
 * Persistencia de los documentos del empleado y sus versiones (CU-021, CU-023,
 * CU-026, CU-028, CU-029).
 *
 * <p>Un solo puerto para las dos tablas, no dos puertos separados: {@code
 * documento_empleado} y {@code version_documento} se escriben siempre juntas
 * —crear un documento exige su primera versión; reemplazar exige marcar la
 * versión anterior como no vigente en la misma operación que inserta la
 * nueva (INV-DOC-02)— y separarlas obligaría a cada caso de uso a coordinar
 * dos puertos para una sola operación de negocio.</p>
 *
 * <p><b>No hay operación de borrado.</b> RN-19: retirar de la vista es
 * {@link DocumentoEmpleado#retirarDeVista}, un cambio de estado que pasa por
 * {@link #guardar}, no una eliminación.</p>
 */
public interface DocumentoEmpleadoRepositorio {

    /** Crea o actualiza la clasificación del documento (sin tocar sus versiones). */
    DocumentoEmpleado guardar(DocumentoEmpleado documento);

    Optional<DocumentoEmpleado> porId(DocumentoId id);

    /**
     * CU-021 paso 5 · el documento vigente de ese tipo, dentro de este periodo
     * laboral (no del empleado en general): es el alcance exacto de
     * {@code uq_documento_tipo_vigente}. Tras un reingreso (RN-13), el periodo
     * nuevo no ve los documentos del periodo anterior.
     */
    Optional<DocumentoEmpleado> vigenteDe(PeriodoLaboralId periodoLaboralId, TipoDocumentoId tipoDocumentoId);

    /** La versión vigente de un documento, si tiene alguna (para saber su número y marcarla). */
    Optional<VersionDocumento> versionVigenteDe(DocumentoId documentoId);

    /**
     * Inserta la versión y, si el documento ya tenía una versión vigente, la
     * marca como no vigente en la misma operación (INV-DOC-02): nunca puede
     * haber un instante con dos versiones vigentes ni con ninguna.
     */
    VersionDocumento agregarVersion(VersionDocumento version);
}
