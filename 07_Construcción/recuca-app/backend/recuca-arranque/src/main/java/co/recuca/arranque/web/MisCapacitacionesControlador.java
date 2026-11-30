package co.recuca.arranque.web;

import co.recuca.arranque.web.CapacitacionesDto.ActividadDto;
import co.recuca.arranque.web.CapacitacionesDto.AsistenciaDto;
import co.recuca.arranque.web.CapacitacionesDto.CuestionarioDto;
import co.recuca.arranque.web.CapacitacionesDto.PeticionRespuestas;
import co.recuca.arranque.web.CapacitacionesExternasEInduccionesControlador.InduccionDto;
import co.recuca.arranque.web.CapacitacionesExternasEInduccionesControlador.ResultadoInduccionDto;
import co.recuca.capacitaciones.aplicacion.casodeuso.ConfirmarAsistenciaPorQr;
import co.recuca.capacitaciones.aplicacion.casodeuso.ConsultarResultados;
import co.recuca.capacitaciones.aplicacion.casodeuso.GestionarInducciones;
import co.recuca.capacitaciones.aplicacion.casodeuso.ResponderQuiz;
import co.recuca.capacitaciones.aplicacion.puerto.ActorDeLaOperacion;
import co.recuca.compartido.dominio.EmpleadoId;
import co.recuca.compartido.dominio.ReglaDeNegocioViolada;
import co.recuca.seguridad.dominio.CuentaAcceso;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * M09 · lo que hace el propio empleado: confirmar asistencia con el QR
 * (CU-075), responder el quiz (CU-077), ver sus capacitaciones y presentar la
 * inducción (CU-082).
 *
 * <p><b>Titular</b>: el empleado sale SIEMPRE de la sesión autenticada, nunca
 * de un dato de la petición (DEC-089, RF-CAP-05). Cualquier rol que tenga un
 * empleado asociado puede usarlas; la cuenta de respaldo, que no lo tiene,
 * recibe 409 {@code CUENTA_SIN_EMPLEADO}.</p>
 */
@RestController
@RequestMapping("/api/capacitaciones")
public class MisCapacitacionesControlador {

    private final ConfirmarAsistenciaPorQr confirmar;
    private final ResponderQuiz quiz;
    private final ConsultarResultados resultados;
    private final GestionarInducciones inducciones;

    public MisCapacitacionesControlador(ConfirmarAsistenciaPorQr confirmar, ResponderQuiz quiz,
                                        ConsultarResultados resultados, GestionarInducciones inducciones) {
        this.confirmar = confirmar;
        this.quiz = quiz;
        this.resultados = resultados;
        this.inducciones = inducciones;
    }

    private static EmpleadoId empleadoDeLaSesion(HttpServletRequest http) {
        CuentaAcceso cuenta = (CuentaAcceso) http.getAttribute(FiltroDeSesion.ATRIBUTO_CUENTA);
        return cuenta.empleadoId().orElseThrow(() -> new ReglaDeNegocioViolada("CUENTA_SIN_EMPLEADO",
                "Esta cuenta no está asociada a ningún empleado: no puede registrar asistencia ni presentar "
                + "inducciones (RF-USR-16, DEC-025)."));
    }

    private static ActorDeLaOperacion actor(HttpServletRequest http) {
        CuentaAcceso cuenta = (CuentaAcceso) http.getAttribute(FiltroDeSesion.ATRIBUTO_CUENTA);
        return ActorDeLaOperacion.de(cuenta.id().orElseThrow(), cuenta.rol().name(), cuenta.esDeRespaldo());
    }

    // ==================================================================
    // CU-075 · confirmar con el QR
    // ==================================================================

    public record ConsultaDto(long sesionId, String actividad, String plan, LocalDate fecha, Instant ventanaInicio,
                              Instant ventanaFin, String estadoVentana, AsistenciaDto asistencia, boolean tieneQuiz) {}

    public record ConfirmacionDto(AsistenciaDto asistencia, boolean yaRegistrada, boolean tieneQuiz) {}

    @GetMapping("/asistencia/{codigo}")
    public ConsultaDto consultar(@PathVariable String codigo, HttpServletRequest http) {
        ConfirmarAsistenciaPorQr.Consulta c = confirmar.consultar(codigo, empleadoDeLaSesion(http));
        return new ConsultaDto(c.sesionId(), c.actividad(), c.plan().name(), c.fecha(), c.ventanaInicio(),
                c.ventanaFin(), c.ventana().name(), c.asistencia().map(AsistenciaDto::de).orElse(null), c.tieneQuiz());
    }

    @PostMapping("/asistencia/{codigo}/confirmacion")
    public ConfirmacionDto confirmar(@PathVariable String codigo, HttpServletRequest http) {
        ConfirmarAsistenciaPorQr.Resultado r = confirmar.confirmar(codigo, empleadoDeLaSesion(http), actor(http));
        return new ConfirmacionDto(AsistenciaDto.de(r.asistencia()), r.yaRegistrada(), r.tieneQuiz());
    }

    // ==================================================================
    // CU-077 · quiz
    // ==================================================================

    public record QuizDto(AsistenciaDto asistencia, String actividad, CuestionarioDto cuestionario,
                          Map<Long, Long> respuestas) {}

    public record ResultadoQuizDto(BigDecimal puntaje, Boolean apruebaMinimo, BigDecimal puntajeMinimo) {}

    /** Sin la respuesta correcta: la ve solo el administrador. */
    @GetMapping("/mis-asistencias/{id}/quiz")
    public QuizDto verQuiz(@PathVariable long id, HttpServletRequest http) {
        ResponderQuiz.Quiz q = quiz.consultar(id, empleadoDeLaSesion(http));
        return new QuizDto(AsistenciaDto.de(q.asistencia()), q.actividad(),
                q.cuestionario().map(c -> CuestionarioDto.de(c, false)).orElse(null), q.respuestas());
    }

    @PostMapping("/mis-asistencias/{id}/quiz")
    public ResultadoQuizDto responderQuiz(@PathVariable long id, @RequestBody PeticionRespuestas p,
                                          HttpServletRequest http) {
        ResponderQuiz.Resultado r = quiz.responder(id, empleadoDeLaSesion(http), p.comoMapa(), actor(http));
        return new ResultadoQuizDto(r.puntaje(), r.apruebaMinimo(), r.puntajeMinimo());
    }

    // ==================================================================
    // «Mis capacitaciones»
    // ==================================================================

    public record SesionConvocadaDto(long sesionId, ActividadDto actividad, int mes, LocalDate fecha,
                                     Instant ventanaInicio, Instant ventanaFin, String estadoVentana, String enlace,
                                     AsistenciaDto asistencia, boolean quizPendiente) {}

    public record MiInduccionDto(InduccionDto induccion, ResultadoInduccionDto resultado) {}

    public record MisCapacitacionesDto(List<SesionConvocadaDto> sesiones, List<MiInduccionDto> inducciones) {}

    @GetMapping("/mis-capacitaciones")
    public MisCapacitacionesDto misCapacitaciones(HttpServletRequest http) {
        EmpleadoId yo = empleadoDeLaSesion(http);
        return new MisCapacitacionesDto(
                resultados.misSesiones(yo).stream().map(s -> new SesionConvocadaDto(s.sesion().id(),
                        ActividadDto.de(s.actividad()), s.sesion().mes(), s.sesion().fecha(),
                        s.sesion().ventana() == null ? null : s.sesion().ventana().inicio(),
                        s.sesion().ventana() == null ? null : s.sesion().ventana().fin(),
                        s.ventana() == null ? null : s.ventana().name(), s.enlace(),
                        s.asistencia().map(AsistenciaDto::de).orElse(null), s.quizPendiente())).toList(),
                inducciones.misInducciones(yo).stream().map(i -> new MiInduccionDto(InduccionDto.de(i.induccion()),
                        i.resultado().map(ResultadoInduccionDto::de).orElse(null))).toList());
    }

    // ==================================================================
    // CU-082 · presentar la inducción
    // ==================================================================

    public record PresentacionDto(InduccionDto induccion, CuestionarioDto examen, ResultadoInduccionDto resultado,
                                  Map<Long, Long> respuestas) {}

    @GetMapping("/mis-inducciones/{id}")
    public PresentacionDto induccion(@PathVariable long id, HttpServletRequest http) {
        GestionarInducciones.MiInduccion m = inducciones.paraPresentar(id, empleadoDeLaSesion(http));
        return new PresentacionDto(InduccionDto.de(m.induccion()),
                m.examen().map(c -> CuestionarioDto.de(c, false)).orElse(null),
                m.resultado().map(ResultadoInduccionDto::de).orElse(null), m.respuestas());
    }

    @PostMapping("/mis-inducciones/{id}/examen")
    public ResultadoInduccionDto presentar(@PathVariable long id, @RequestBody PeticionRespuestas p,
                                           HttpServletRequest http) {
        return ResultadoInduccionDto.de(inducciones.presentar(id, empleadoDeLaSesion(http), p.comoMapa(), actor(http)));
    }

}
