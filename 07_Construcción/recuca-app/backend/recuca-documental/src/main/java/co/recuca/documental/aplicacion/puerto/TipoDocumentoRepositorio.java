package co.recuca.documental.aplicacion.puerto;

import co.recuca.documental.dominio.TipoDocumento;
import co.recuca.documental.dominio.TipoDocumentoId;

import java.util.List;
import java.util.Optional;

/** Puerto de persistencia del catálogo de tipos de documento (CU-020). */
public interface TipoDocumentoRepositorio {

    TipoDocumento guardar(TipoDocumento tipo);

    Optional<TipoDocumento> porId(TipoDocumentoId id);

    /** El catálogo completo, activos y desactivados (CU-020 paso 2). */
    List<TipoDocumento> listar();

    /** Los seleccionables para cargar un documento nuevo (CU-021 paso 2). */
    List<TipoDocumento> activos();
}
