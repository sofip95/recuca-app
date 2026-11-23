package co.recuca.capacitaciones.aplicacion.puerto;

import co.recuca.capacitaciones.dominio.Evidencia;

import java.util.List;
import java.util.Optional;

/** CU-080 · evidencias de las sesiones. Sin borrar: retirar cambia el estado (RN-19). */
public interface EvidenciaRepositorio {

    Evidencia agregar(Evidencia nueva);

    Optional<Evidencia> porId(long id);

    List<Evidencia> deSesion(long sesionId, boolean incluirRetiradas);

    void retirarDeLaVista(long id);
}
