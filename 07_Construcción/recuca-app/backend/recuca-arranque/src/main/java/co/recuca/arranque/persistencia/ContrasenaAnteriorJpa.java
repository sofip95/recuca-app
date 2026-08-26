package co.recuca.arranque.persistencia;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ContrasenaAnteriorJpa extends JpaRepository<ContrasenaAnteriorEntidad, Long> {

    List<ContrasenaAnteriorEntidad> findByCuentaAccesoIdOrderBySustituidaEnDesc(Long cuentaAccesoId);
}
