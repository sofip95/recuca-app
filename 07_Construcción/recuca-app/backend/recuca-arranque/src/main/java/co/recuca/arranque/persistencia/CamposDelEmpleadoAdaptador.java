package co.recuca.arranque.persistencia;

import co.recuca.empleados.aplicacion.puerto.CamposDelEmpleado;
import co.recuca.empleados.dominio.CampoDelEmpleado;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Repository
@Transactional(readOnly = true)
public class CamposDelEmpleadoAdaptador implements CamposDelEmpleado {

    private final CampoEmpleadoJpa jpa;

    public CamposDelEmpleadoAdaptador(CampoEmpleadoJpa jpa) {
        this.jpa = jpa;
    }

    @Override
    public List<CampoDelEmpleado> habilitables() {
        return jpa.habilitables().stream().map(CamposDelEmpleadoAdaptador::aDominio).toList();
    }

    static CampoDelEmpleado aDominio(CampoEmpleadoEntidad e) {
        return new CampoDelEmpleado(e.getId(), e.getCodigo(), e.getNombre(),
                e.getGrupoAnexoD(), e.isHabilitablePorSolicitud(), e.isEsDerivado());
    }
}
