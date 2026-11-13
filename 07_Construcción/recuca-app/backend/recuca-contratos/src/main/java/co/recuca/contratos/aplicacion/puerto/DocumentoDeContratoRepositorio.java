package co.recuca.contratos.aplicacion.puerto;

import co.recuca.contratos.dominio.ContratoId;
import co.recuca.contratos.dominio.DocumentoDeContrato;

import java.util.List;
import java.util.Optional;

/** Persistencia de los documentos generados de un contrato (CU-034). Sin borrado (RN-19). */
public interface DocumentoDeContratoRepositorio {

    /**
     * Inserta el documento y, si el contrato ya tenía uno vigente, lo marca
     * como no vigente en la misma operación ({@code uq_documento_contrato_vigente}).
     */
    DocumentoDeContrato agregar(DocumentoDeContrato documento);

    Optional<DocumentoDeContrato> vigenteDe(ContratoId contratoId);

    /** Todos, del más reciente al más antiguo. */
    List<DocumentoDeContrato> deContrato(ContratoId contratoId);
}
