package co.recuca.arranque.persistencia;

import co.recuca.compartido.dominio.CuentaAccesoId;
import co.recuca.seguridad.aplicacion.puerto.ContrasenaAnteriorRepositorio;
import co.recuca.seguridad.dominio.ContrasenaHash;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

@Repository
@Transactional
public class ContrasenaAnteriorAdaptador implements ContrasenaAnteriorRepositorio {

    private final ContrasenaAnteriorJpa jpa;

    public ContrasenaAnteriorAdaptador(ContrasenaAnteriorJpa jpa) {
        this.jpa = jpa;
    }

    @Override
    @Transactional(readOnly = true)
    public List<ContrasenaHash> ultimasDeLaCuenta(CuentaAccesoId cuentaAccesoId, int cuantas) {
        return jpa.findByCuentaAccesoIdOrderBySustituidaEnDesc(cuentaAccesoId.valor()).stream()
                .limit(cuantas)
                .map(e -> new ContrasenaHash(e.getContrasenaHash()))
                .toList();
    }

    @Override
    public void registrar(CuentaAccesoId cuentaAccesoId, ContrasenaHash hash, int conservarSolo) {
        ContrasenaAnteriorEntidad nueva = new ContrasenaAnteriorEntidad();
        nueva.setCuentaAccesoId(cuentaAccesoId.valor());
        nueva.setContrasenaHash(hash.valor());
        nueva.setSustituidaEn(Instant.now());
        jpa.save(nueva);

        // Retirar el excedente es la única razón por la que el rol de aplicación
        // tiene DELETE sobre esta tabla (DEC-055, excepción 2 al criterio C6).
        List<ContrasenaAnteriorEntidad> todas =
                jpa.findByCuentaAccesoIdOrderBySustituidaEnDesc(cuentaAccesoId.valor());
        if (todas.size() > conservarSolo) {
            jpa.deleteAll(todas.subList(conservarSolo, todas.size()));
        }
    }
}
