package co.recuca.capacitaciones.aplicacion.puerto;

import co.recuca.capacitaciones.dominio.Cuestionario;

import java.util.Optional;

/** CU-076 · cuestionarios versionados de actividades y exámenes de inducción. */
public interface CuestionarioRepositorio {

    /**
     * Guarda una versión nueva con sus preguntas y opciones, y desmarca la
     * vigente anterior del mismo dueño ANTES de insertar (una sola vigente).
     */
    Cuestionario guardarVersion(Cuestionario nuevo);

    Optional<Cuestionario> porId(long id);

    Optional<Cuestionario> vigenteDeActividad(long actividadId);

    Optional<Cuestionario> vigenteDeInduccion(long induccionId);

    /** 0 si nunca tuvo cuestionario. */
    int ultimaVersionDeActividad(long actividadId);

    int ultimaVersionDeInduccion(long induccionId);

    /** CU-076 FA-01 · dejar la actividad (o la inducción) sin cuestionario vigente. */
    void retirarVigente(Long actividadId, Long induccionId);
}
