package co.recuca.capacitaciones.aplicacion.puerto;

import co.recuca.capacitaciones.dominio.Actividad;
import co.recuca.capacitaciones.dominio.EstadoDeActividad;
import co.recuca.capacitaciones.dominio.TipoDePlan;
import co.recuca.compartido.dominio.EmpleadoId;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/** CU-071, CU-072 · actividades, su público y sus destinatarios resueltos al programar. */
public interface ActividadRepositorio {

    /** Guarda la actividad, el criterio del público (cargos o áreas) y los destinatarios resueltos (paso 6). */
    Actividad crear(Actividad nueva, Set<EmpleadoId> destinatarios);

    Optional<Actividad> porId(long id);

    List<Actividad> porIds(Collection<Long> ids);

    /** CU-072 · las actividades de un plan en un año. */
    List<Actividad> delPlan(TipoDePlan plan, int anio);

    /** Verificación diaria · actividades que aún pueden cambiar de estado. */
    List<Actividad> noEjecutadas();

    List<EmpleadoId> destinatarios(long actividadId);

    void actualizarEstado(long actividadId, EstadoDeActividad estado);
}
