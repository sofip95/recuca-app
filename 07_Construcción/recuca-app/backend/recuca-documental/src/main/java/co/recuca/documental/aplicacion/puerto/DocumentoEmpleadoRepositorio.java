package co.recuca.documental.aplicacion.puerto;

import co.recuca.compartido.dominio.PeriodoLaboralId;
import co.recuca.documental.dominio.DocumentoEmpleado;
import co.recuca.documental.dominio.DocumentoId;
import co.recuca.documental.dominio.TipoDocumentoId;
import co.recuca.documental.dominio.VersionDocumento;

import java.util.List;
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

    /**
     * Todos los documentos del periodo —vigentes y retirados de la vista—,
     * para la ficha del administrador (CU-026, CU-028 FA-01, CU-029) y para
     * CU-027 filtrando por {@code estaVigente()}. Un solo método y no dos
     * porque quien decide qué mostrar es cada caso de uso, no el repositorio.
     */
    List<DocumentoEmpleado> porPeriodo(PeriodoLaboralId periodoLaboralId);

    /**
     * CU-030 paso 2 · todos los documentos {@code VIGENTE} con
     * {@code tieneVencimiento}, de cualquier empleado y periodo. El proceso
     * programado descarta después los de un periodo que ya no es el vigente
     * del empleado (FA-02, RN-11, RN-13): ese filtro cruza a M02 por el
     * puerto diminuto {@code PeriodoLaboralVigenteDelEmpleado} y no pertenece
     * a esta consulta, que solo conoce el esquema documental.
     */
    List<DocumentoEmpleado> vigentesConVencimiento();

    /** La versión vigente de un documento, si tiene alguna (para saber su número y marcarla). */
    Optional<VersionDocumento> versionVigenteDe(DocumentoId documentoId);

    /** Todas las versiones de un documento, de la más reciente a la más antigua (CU-028). */
    List<VersionDocumento> versionesDe(DocumentoId documentoId);

    /**
     * Inserta la versión y, si el documento ya tenía una versión vigente, la
     * marca como no vigente en la misma operación (INV-DOC-02): nunca puede
     * haber un instante con dos versiones vigentes ni con ninguna.
     */
    VersionDocumento agregarVersion(VersionDocumento version);
}
