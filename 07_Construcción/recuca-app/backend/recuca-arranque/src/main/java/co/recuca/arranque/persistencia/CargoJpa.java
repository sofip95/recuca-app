package co.recuca.arranque.persistencia;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface CargoJpa extends JpaRepository<CargoEntidad, Long> {

    @Query("select c from CargoEntidad c where c.estado = 'ACTIVO' order by c.nombre")
    List<CargoEntidad> activosOrdenados();
}
