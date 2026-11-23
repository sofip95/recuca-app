package co.recuca.capacitaciones.aplicacion.casodeuso;

import co.recuca.capacitaciones.aplicacion.puerto.ActividadRepositorio;
import co.recuca.capacitaciones.aplicacion.puerto.ActorDeLaOperacion;
import co.recuca.capacitaciones.aplicacion.puerto.AsistenciaRepositorio;
import co.recuca.capacitaciones.aplicacion.puerto.CuestionarioRepositorio;
import co.recuca.capacitaciones.aplicacion.puerto.SesionRepositorio;
import co.recuca.capacitaciones.dominio.Actividad;
import co.recuca.capacitaciones.dominio.Asistencia;
import co.recuca.capacitaciones.dominio.Cuestionario;
import co.recuca.capacitaciones.dominio.Cuestionario.Calificacion;
import co.recuca.compartido.auditoria.AccionAuditable;
import co.recuca.compartido.auditoria.Auditor;
import co.recuca.compartido.auditoria.Instantanea;
import co.recuca.compartido.dominio.EmpleadoId;
import co.recuca.compartido.dominio.GestorDeTransacciones;
import co.recuca.compartido.dominio.RecursoNoEncontrado;
import co.recuca.compartido.dominio.ReglaDeNegocioViolada;
import co.recuca.compartido.dominio.Reloj;

import java.math.BigDecimal;
import java.util.Map;
import java.util.Optional;

/**
 * CU-077 · Responder el quiz de la capacitación (RF-CAP-06). Nativo, no
 * Google Forms: el resultado queda asociado al empleado y a la capacitación
 * sin pasos manuales (criterio 1, §6.7).
 *
 * <p>Trazabilidad: RN-07, RN-19 (el resultado no se sobrescribe).</p>
 *
 * <p>Abandonar no borra la asistencia: el quiz queda pendiente (FA-01). Un
 * resultado bajo el mínimo se registra tal cual y no invalida la asistencia
 * (FA-02); se le señala al administrador en los resultados de la sesión.</p>
 */
public class ResponderQuiz {

    private final AsistenciaRepositorio asistencias;
    private final SesionRepositorio sesiones;
    private final ActividadRepositorio actividades;
    private final CuestionarioRepositorio cuestionarios;
    private final GestorDeTransacciones transacciones;
    private final Reloj reloj;
    private final Bitacora bitacora;

    public ResponderQuiz(AsistenciaRepositorio asistencias, SesionRepositorio sesiones,
                         ActividadRepositorio actividades, CuestionarioRepositorio cuestionarios, Auditor auditor,
                         GestorDeTransacciones transacciones, Reloj reloj) {
        this.asistencias = asistencias;
        this.sesiones = sesiones;
        this.actividades = actividades;
        this.cuestionarios = cuestionarios;
        this.transacciones = transacciones;
        this.reloj = reloj;
        this.bitacora = new Bitacora(auditor);
    }

    /**
     * Lo que ve el empleado: el cuestionario a responder, o su resultado si ya
     * respondió (FE-02). {@code cuestionario} es la versión respondida o, si no
     * ha respondido, la vigente.
     */
    public record Quiz(Asistencia asistencia, String actividad, Optional<Cuestionario> cuestionario,
                       Map<Long, Long> respuestas) {}

    public record Resultado(BigDecimal puntaje, Boolean apruebaMinimo, BigDecimal puntajeMinimo) {}

    public Quiz consultar(long asistenciaId, EmpleadoId empleado) {
        Asistencia asistencia = propia(asistenciaId, empleado);
        Actividad actividad = actividadDe(asistencia);
        if (asistencia.quizRespondido()) {
            return new Quiz(asistencia, actividad.nombre(), cuestionarios.porId(asistencia.cuestionarioId()),
                    asistencias.respuestasDe(asistenciaId));
        }
        return new Quiz(asistencia, actividad.nombre(), cuestionarios.vigenteDeActividad(actividad.id()), Map.of());
    }

    /** Pasos 2 a 8. */
    public Resultado responder(long asistenciaId, EmpleadoId empleado, Map<Long, Long> respuestas,
                               ActorDeLaOperacion actor) {
        return transacciones.enTransaccion(() -> {
            Asistencia asistencia = propia(asistenciaId, empleado);
            // FE-02 · no se responde dos veces (criterio 4).
            if (asistencia.quizRespondido()) {
                throw new ReglaDeNegocioViolada("QUIZ_YA_RESPONDIDO",
                        "Usted ya respondió este cuestionario; su resultado fue " + asistencia.puntaje() + ".");
            }
            Actividad actividad = actividadDe(asistencia);
            Cuestionario cuestionario = cuestionarios.vigenteDeActividad(actividad.id()).orElseThrow(() ->
                    new ReglaDeNegocioViolada("SIN_CUESTIONARIO", "Esta capacitación no tiene cuestionario."));
            Calificacion c = cuestionario.calificar(respuestas == null ? Map.of() : respuestas);   // FE-01

            asistencias.registrarResultadoDeQuiz(asistenciaId, cuestionario.id(), c.puntaje(), c.apruebaMinimo(),
                    reloj.ahora(), respuestas);
            bitacora.registrar(AccionAuditable.QUIZ_RESPONDIDO, "asistencia_actividad", asistenciaId, actor,
                    empleado, asistencia.periodoLaboralId(),
                    Instantanea.de().con("cuestionarioId", cuestionario.id())
                            .con("version", cuestionario.numeroVersion())
                            .con("puntaje", c.puntaje())
                            .con("apruebaMinimo", c.apruebaMinimo()).json(),
                    "Quiz respondido (CU-077)");
            return new Resultado(c.puntaje(), c.apruebaMinimo(), cuestionario.puntajeMinimo());
        });
    }

    /** La asistencia tiene que ser del propio empleado: si no, para él no existe (DEC-089). */
    private Asistencia propia(long asistenciaId, EmpleadoId empleado) {
        return asistencias.porId(asistenciaId).filter(a -> a.empleadoId().equals(empleado))
                .orElseThrow(() -> new RecursoNoEncontrado("La asistencia no existe."));
    }

    private Actividad actividadDe(Asistencia a) {
        long actividadId = sesiones.porId(a.sesionId()).orElseThrow().actividadId();
        return actividades.porId(actividadId).orElseThrow();
    }
}
