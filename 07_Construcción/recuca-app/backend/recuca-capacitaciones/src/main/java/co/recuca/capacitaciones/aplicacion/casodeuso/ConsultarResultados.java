package co.recuca.capacitaciones.aplicacion.casodeuso;

import co.recuca.capacitaciones.aplicacion.puerto.ActividadRepositorio;
import co.recuca.capacitaciones.aplicacion.puerto.AsistenciaRepositorio;
import co.recuca.capacitaciones.aplicacion.puerto.CapacitacionExternaRepositorio;
import co.recuca.capacitaciones.aplicacion.puerto.CodigosQr;
import co.recuca.capacitaciones.aplicacion.puerto.ConvocatoriaRepositorio;
import co.recuca.capacitaciones.aplicacion.puerto.CuestionarioRepositorio;
import co.recuca.capacitaciones.aplicacion.puerto.EmpleadosParaCapacitaciones;
import co.recuca.capacitaciones.aplicacion.puerto.EmpleadosParaCapacitaciones.Empleado;
import co.recuca.capacitaciones.aplicacion.puerto.InduccionRepositorio;
import co.recuca.capacitaciones.aplicacion.puerto.SesionRepositorio;
import co.recuca.capacitaciones.dominio.Actividad;
import co.recuca.capacitaciones.dominio.Asistencia;
import co.recuca.capacitaciones.dominio.CapacitacionExterna;
import co.recuca.capacitaciones.dominio.Convocatoria;
import co.recuca.capacitaciones.dominio.Cuestionario;
import co.recuca.capacitaciones.dominio.EstadoDeSesion;
import co.recuca.capacitaciones.dominio.EstadoDeVentana;
import co.recuca.capacitaciones.dominio.Induccion;
import co.recuca.capacitaciones.dominio.ResultadoDeInduccion;
import co.recuca.capacitaciones.dominio.SesionDeActividad;
import co.recuca.compartido.dominio.EmpleadoId;
import co.recuca.compartido.dominio.PeriodoLaboralId;
import co.recuca.compartido.dominio.RecursoNoEncontrado;
import co.recuca.compartido.dominio.Reloj;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.Collectors;

/**
 * CU-078 · Consultar resultados de asistencia y quiz, su FA-01 (histórico
 * del empleado) y la vista del propio empleado («Mis capacitaciones»).
 *
 * <p>Trazabilidad: RF-CAP-05, RF-CAP-06, RN-07, RN-13, RN-19. Nada se
 * modifica.</p>
 *
 * <p>El origen de cada asistencia se muestra siempre (criterio 1): una
 * confirmada por el propio empleado y una registrada por el administrador
 * tienen distinto valor probatorio. FA-02 (exportar) no se construye: era
 * CU-118-A (DEC-204).</p>
 */
public class ConsultarResultados {

    private final SesionRepositorio sesiones;
    private final ActividadRepositorio actividades;
    private final AsistenciaRepositorio asistencias;
    private final ConvocatoriaRepositorio convocatorias;
    private final CuestionarioRepositorio cuestionarios;
    private final CapacitacionExternaRepositorio externas;
    private final InduccionRepositorio inducciones;
    private final EmpleadosParaCapacitaciones empleados;
    private final CodigosQr codigos;
    private final Reloj reloj;

    public ConsultarResultados(SesionRepositorio sesiones, ActividadRepositorio actividades,
                               AsistenciaRepositorio asistencias, ConvocatoriaRepositorio convocatorias,
                               CuestionarioRepositorio cuestionarios, CapacitacionExternaRepositorio externas,
                               InduccionRepositorio inducciones, EmpleadosParaCapacitaciones empleados,
                               CodigosQr codigos, Reloj reloj) {
        this.sesiones = sesiones;
        this.actividades = actividades;
        this.asistencias = asistencias;
        this.convocatorias = convocatorias;
        this.cuestionarios = cuestionarios;
        this.externas = externas;
        this.inducciones = inducciones;
        this.empleados = empleados;
        this.codigos = codigos;
        this.reloj = reloj;
    }

    public record Asistente(Asistencia asistencia, Empleado empleado) {}

    public record ResultadosDeSesion(SesionDeActividad sesion, Actividad actividad, List<Asistente> asistentes,
                                     List<Empleado> convocadosSinAsistencia, Optional<Cuestionario> cuestionario) {}

    public record DetalleDeRespuestas(Asistente asistente, Cuestionario cuestionario, Map<Long, Long> respuestas) {}

    public record AsistenciaConActividad(Asistencia asistencia, SesionDeActividad sesion, Actividad actividad) {}

    public record InduccionConResultado(Induccion induccion, ResultadoDeInduccion resultado) {}

    public record Historial(Empleado empleado, List<AsistenciaConActividad> asistencias,
                            List<CapacitacionExterna> externas, List<InduccionConResultado> inducciones) {}

    /** Una convocatoria vista por el empleado, con lo que puede hacer en ella. */
    public record SesionConvocada(SesionDeActividad sesion, Actividad actividad, EstadoDeVentana ventana,
                                  String enlace, Optional<Asistencia> asistencia, boolean quizPendiente) {}

    /** Pasos 1 a 3, FE-01 · asistentes con su origen y resultado, y convocados que no asistieron. */
    public ResultadosDeSesion deSesion(long sesionId) {
        SesionDeActividad sesion = sesiones.porId(sesionId)
                .orElseThrow(() -> new RecursoNoEncontrado("La sesión no existe."));
        Actividad actividad = actividades.porId(sesion.actividadId()).orElseThrow();
        List<Asistencia> lista = asistencias.deSesion(sesionId);

        // Los convocados de la sesión; si nunca se convocó (histórico, FE-03), los destinatarios de la actividad.
        Set<EmpleadoId> convocados = convocatorias.convocados(sesionId);
        if (convocados.isEmpty()) convocados = new HashSet<>(actividades.destinatarios(actividad.id()));
        Set<EmpleadoId> conAsistencia = lista.stream().map(Asistencia::empleadoId).collect(Collectors.toSet());

        Set<EmpleadoId> todos = new LinkedHashSet<>(convocados);
        todos.addAll(conAsistencia);
        Map<EmpleadoId, Empleado> nombres = empleados.porIds(todos);

        List<Asistente> asistentes = lista.stream()
                .map(a -> new Asistente(a, nombres.get(a.empleadoId())))
                .sorted(Comparator.comparing(x -> x.empleado().nombreCompleto(), String.CASE_INSENSITIVE_ORDER))
                .toList();
        List<Empleado> ausentes = convocados.stream().filter(id -> !conAsistencia.contains(id))
                .map(nombres::get).filter(e -> e != null)
                .sorted(Comparator.comparing(Empleado::nombreCompleto, String.CASE_INSENSITIVE_ORDER)).toList();
        return new ResultadosDeSesion(sesion, actividad, asistentes, ausentes,
                cuestionarios.vigenteDeActividad(actividad.id()));
    }

    /** Paso 4 · el quiz de un empleado, contra la versión que respondió. */
    public DetalleDeRespuestas respuestas(long asistenciaId) {
        Asistencia a = asistencias.porId(asistenciaId)
                .orElseThrow(() -> new RecursoNoEncontrado("La asistencia no existe."));
        if (!a.quizRespondido()) {
            throw new RecursoNoEncontrado("El empleado aún no respondió el cuestionario.");
        }
        Empleado e = empleados.porId(a.empleadoId()).orElseThrow();
        return new DetalleDeRespuestas(new Asistente(a, e), cuestionarios.porId(a.cuestionarioId()).orElseThrow(),
                asistencias.respuestasDe(asistenciaId));
    }

    /**
     * FA-01 · todo lo que el empleado hizo en capacitación: asistencias,
     * externas e inducciones (CU-081 y CU-082 criterio 4). Por omisión solo el
     * periodo laboral vigente (RN-13); los anteriores, si se piden.
     */
    public Historial historial(EmpleadoId empleadoId, boolean incluirPeriodosAnteriores) {
        Optional<PeriodoLaboralId> vigente = empleados.periodoVigente(empleadoId);
        return historial(empleadoId, p -> incluirPeriodosAnteriores || vigente.map(p::equals).orElse(false));
    }

    /** CU-018 paso 5 y FA-01 · lo de un solo vínculo del empleado, normalmente uno cerrado (DEC-207). */
    public Historial historialDelPeriodo(EmpleadoId empleadoId, PeriodoLaboralId periodo) {
        return historial(empleadoId, periodo::equals);
    }

    private Historial historial(EmpleadoId empleadoId, Predicate<PeriodoLaboralId> delAlcance) {
        Empleado empleado = empleados.porId(empleadoId)
                .orElseThrow(() -> new RecursoNoEncontrado("El empleado no existe."));

        List<Asistencia> propias = asistencias.deEmpleado(empleadoId).stream()
                .filter(a -> delAlcance.test(a.periodoLaboralId())).toList();
        List<AsistenciaConActividad> conActividad = conActividad(propias);

        List<CapacitacionExterna> ext = externas.deEmpleado(empleadoId).stream()
                .filter(c -> c.participantes().stream().anyMatch(p -> p.empleadoId().equals(empleadoId)
                        && delAlcance.test(p.periodoLaboralId())))
                .toList();
        List<InduccionConResultado> ind = inducciones.resultadosDeEmpleado(empleadoId).stream()
                .filter(r -> delAlcance.test(r.periodoLaboralId()))
                .map(r -> new InduccionConResultado(inducciones.porId(r.induccionId()).orElseThrow(), r))
                .toList();
        return new Historial(empleado, conActividad, ext, ind);
    }

    /**
     * «Mis capacitaciones» · las sesiones a las que el empleado fue convocado
     * y las que tiene registradas, con el enlace de confirmación (el mismo del
     * correo) y si le queda un quiz por responder.
     */
    public List<SesionConvocada> misSesiones(EmpleadoId empleado) {
        Map<Long, Asistencia> porSesion = asistencias.deEmpleado(empleado).stream()
                .collect(Collectors.toMap(Asistencia::sesionId, a -> a, (x, y) -> x));
        Set<Long> ids = new LinkedHashSet<>();
        convocatorias.deEmpleado(empleado).stream().map(Convocatoria::sesionId).forEach(ids::add);
        ids.addAll(porSesion.keySet());

        List<SesionConvocada> resultado = new ArrayList<>();
        for (long id : ids) {
            SesionDeActividad s = sesiones.porId(id).orElse(null);
            if (s == null || s.estado() == EstadoDeSesion.CANCELADA) continue;
            Actividad actividad = actividades.porId(s.actividadId()).orElseThrow();
            Optional<Asistencia> asistencia = Optional.ofNullable(porSesion.get(id));
            boolean quizPendiente = asistencia.isPresent() && !asistencia.get().quizRespondido()
                    && cuestionarios.vigenteDeActividad(actividad.id()).isPresent();
            EstadoDeVentana ventana = s.ventana() == null ? null : s.ventana().estadoEn(reloj.ahora());
            String enlace = s.tieneQrVigente() && ventana != EstadoDeVentana.CERRADA
                    ? codigos.enlaceDeConfirmacion(s.codigoQr()) : null;
            resultado.add(new SesionConvocada(s, actividad, ventana, enlace, asistencia, quizPendiente));
        }
        resultado.sort(Comparator.comparing((SesionConvocada c) -> c.sesion().fecha(),
                Comparator.nullsLast(Comparator.reverseOrder())));
        return resultado;
    }

    private List<AsistenciaConActividad> conActividad(Collection<Asistencia> lista) {
        List<AsistenciaConActividad> r = new ArrayList<>();
        for (Asistencia a : lista) {
            SesionDeActividad s = sesiones.porId(a.sesionId()).orElseThrow();
            r.add(new AsistenciaConActividad(a, s, actividades.porId(s.actividadId()).orElseThrow()));
        }
        r.sort(Comparator.comparing((AsistenciaConActividad x) -> x.asistencia().registradaEn()).reversed());
        return r;
    }
}
