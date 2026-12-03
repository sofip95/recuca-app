package co.recuca.capacitaciones.aplicacion.puerto;

import co.recuca.capacitaciones.dominio.Induccion;
import co.recuca.capacitaciones.dominio.ResultadoDeInduccion;
import co.recuca.compartido.dominio.EmpleadoId;
import co.recuca.compartido.dominio.PeriodoLaboralId;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** CU-082 · inducciones, sus resultados por periodo laboral y los avisos de pendiente. */
public interface InduccionRepositorio {

    Induccion crear(Induccion nueva);

    void actualizar(Induccion induccion);

    Optional<Induccion> porId(long id);

    List<Induccion> listar();

    Optional<ResultadoDeInduccion> resultadoEnPeriodo(long induccionId, PeriodoLaboralId periodo);

    /** Guarda el resultado y, si lo hay, las respuestas del examen. La unicidad por periodo la garantiza la base. */
    ResultadoDeInduccion registrarResultado(ResultadoDeInduccion nuevo, Map<Long, Long> respuestas);

    Optional<ResultadoDeInduccion> resultadoPorId(long id);

    List<ResultadoDeInduccion> resultados(long induccionId);

    List<ResultadoDeInduccion> resultadosDeEmpleado(EmpleadoId empleado);

    Map<Long, Long> respuestasDe(long resultadoId);

    boolean fueAvisado(long induccionId, PeriodoLaboralId periodo);

    void registrarAviso(long induccionId, PeriodoLaboralId periodo, Instant cuando);
}
