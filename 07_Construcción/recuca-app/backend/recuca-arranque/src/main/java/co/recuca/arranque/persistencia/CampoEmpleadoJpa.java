package co.recuca.arranque.persistencia;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface CampoEmpleadoJpa extends JpaRepository<CampoEmpleadoEntidad, Long> {

    /**
     * Los habilitables, en el orden de presentación del Anexo D.
     *
     * <p>Se ordena por grupo y orden y no solo por orden: el número es único
     * dentro del formulario completo, pero la pantalla los agrupa, y una lista
     * que saltara de identidad a tallas y volviera a identidad sería ilegible.</p>
     */
    @Query("select c from CampoEmpleadoEntidad c where c.habilitablePorSolicitud = true "
         + "order by c.orden")
    List<CampoEmpleadoEntidad> habilitables();

    @Query("select c from CampoEmpleadoEntidad c order by c.orden")
    List<CampoEmpleadoEntidad> todosOrdenados();
}
