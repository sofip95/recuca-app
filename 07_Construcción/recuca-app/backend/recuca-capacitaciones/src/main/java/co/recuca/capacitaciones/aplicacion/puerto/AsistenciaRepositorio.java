package co.recuca.capacitaciones.aplicacion.puerto;

import co.recuca.capacitaciones.dominio.Asistencia;
import co.recuca.compartido.dominio.EmpleadoId;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Asistencias y resultados de quiz (CU-075, CU-077, CU-078, CU-079). */
public interface AsistenciaRepositorio {

    Optional<Asistencia> deEmpleadoEnSesion(long sesionId, EmpleadoId empleado);

    /** La unicidad (sesión, empleado) la garantiza además {@code uq_asistencia_sesion_empleado}. */
    Asistencia registrar(Asistencia nueva);

    Optional<Asistencia> porId(long id);

    List<Asistencia> deSesion(long sesionId);

    List<Asistencia> deEmpleado(EmpleadoId empleado);

    boolean hayAsistencias(long sesionId);

    /** CU-077 pasos 4 y 5 · el resultado y las respuestas, con la versión respondida. Nunca se sobrescribe. */
    void registrarResultadoDeQuiz(long asistenciaId, long cuestionarioId, BigDecimal puntaje, Boolean apruebaMinimo,
                                  Instant respondidoEn, Map<Long, Long> respuestas);

    /** CU-078 paso 4 · pregunta → opción elegida. */
    Map<Long, Long> respuestasDe(long asistenciaId);
}
