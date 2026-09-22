package co.recuca.arranque.persistencia;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface TipoDocumentoJpa extends JpaRepository<TipoDocumentoEntidad, Long> {

    @Query("select t from TipoDocumentoEntidad t where t.estado = 'ACTIVO' order by t.nombre")
    List<TipoDocumentoEntidad> activosOrdenados();

    @Query("select t from TipoDocumentoEntidad t order by t.estado, t.nombre")
    List<TipoDocumentoEntidad> todosOrdenados();
}
