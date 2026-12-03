package co.recuca.arranque.web;

import co.recuca.arranque.tareas.CapacitacionesProgramada;
import co.recuca.arranque.web.CapacitacionesDto.ActividadDto;
import co.recuca.arranque.web.CapacitacionesDto.AsistenciaDto;
import co.recuca.arranque.web.CapacitacionesDto.CuestionarioDto;
import co.recuca.arranque.web.CapacitacionesDto.EmpleadoDto;
import co.recuca.arranque.web.CapacitacionesDto.EvidenciaDto;
import co.recuca.arranque.web.CapacitacionesDto.PublicoDto;
import co.recuca.arranque.web.CapacitacionesDto.SesionDto;
import co.recuca.capacitaciones.aplicacion.casodeuso.ConfigurarCuestionario;
import co.recuca.capacitaciones.aplicacion.casodeuso.ConsultarCalendario;
import co.recuca.capacitaciones.aplicacion.casodeuso.ConsultarEjecucionDelPlan;
import co.recuca.capacitaciones.aplicacion.casodeuso.ConsultarResultados;
import co.recuca.capacitaciones.aplicacion.casodeuso.ConvocarSesion;
import co.recuca.capacitaciones.aplicacion.casodeuso.GestionarEvidencias;
import co.recuca.capacitaciones.aplicacion.casodeuso.GestionarSesiones;
import co.recuca.capacitaciones.aplicacion.casodeuso.ProgramarActividad;
import co.recuca.capacitaciones.aplicacion.casodeuso.RegistrarAsistenciaManual;
import co.recuca.capacitaciones.aplicacion.puerto.ActorDeLaOperacion;
import co.recuca.capacitaciones.aplicacion.puerto.CodigosQr;
import co.recuca.capacitaciones.dominio.Cuestionario.PreguntaNueva;
import co.recuca.capacitaciones.dominio.EjecucionDelPlan.Periodo;
import co.recuca.capacitaciones.dominio.PublicoObjetivo;
import co.recuca.capacitaciones.dominio.TipoDePlan;
import co.recuca.capacitaciones.dominio.TipoDePublico;
import co.recuca.compartido.dominio.EmpleadoId;
import co.recuca.compartido.dominio.ReglaDeNegocioViolada;
import co.recuca.compartido.dominio.Reloj;
import co.recuca.seguridad.dominio.CuentaAcceso;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.CacheControl;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * M09 · las pantallas del administrador (CU-071 a CU-080, CU-083). Solo
 * administrador (DEC-039). Las del empleado están en
 * {@link MisCapacitacionesControlador}; las externas y las inducciones, en
 * {@link CapacitacionesExternasEInduccionesControlador}.
 */
@RestController
@RequestMapping("/api/capacitaciones")
@PreAuthorize("hasRole('ADMINISTRADOR')")
public class CapacitacionesControlador {

    private final ProgramarActividad programar;
    private final ConsultarCalendario calendario;
    private final GestionarSesiones sesiones;
    private final ConvocarSesion convocar;
    private final ConfigurarCuestionario cuestionario;
    private final ConsultarResultados resultados;
    private final RegistrarAsistenciaManual manual;
    private final GestionarEvidencias evidencias;
    private final ConsultarEjecucionDelPlan ejecucion;
    private final CapacitacionesProgramada tarea;
    private final CodigosQr codigos;
    private final Reloj reloj;

    public CapacitacionesControlador(ProgramarActividad programar, ConsultarCalendario calendario,
                                     GestionarSesiones sesiones, ConvocarSesion convocar,
                                     ConfigurarCuestionario cuestionario, ConsultarResultados resultados,
                                     RegistrarAsistenciaManual manual, GestionarEvidencias evidencias,
                                     ConsultarEjecucionDelPlan ejecucion, CapacitacionesProgramada tarea,
                                     CodigosQr codigos, Reloj reloj) {
        this.programar = programar;
        this.calendario = calendario;
        this.sesiones = sesiones;
        this.convocar = convocar;
        this.cuestionario = cuestionario;
        this.resultados = resultados;
        this.manual = manual;
        this.evidencias = evidencias;
        this.ejecucion = ejecucion;
        this.tarea = tarea;
        this.codigos = codigos;
        this.reloj = reloj;
    }

    static ActorDeLaOperacion actor(HttpServletRequest http) {
        CuentaAcceso cuenta = (CuentaAcceso) http.getAttribute(FiltroDeSesion.ATRIBUTO_CUENTA);
        return ActorDeLaOperacion.de(cuenta.id().orElseThrow(), cuenta.rol().name(), cuenta.esDeRespaldo());
    }

    private SesionDto sesion(co.recuca.capacitaciones.dominio.SesionDeActividad s) {
        return SesionDto.de(s, reloj.ahora(), codigos::enlaceDeConfirmacion);
    }

    // ==================================================================
    // CU-071 · programar y reprogramar
    // ==================================================================

    static PublicoObjetivo publico(PublicoDto p) {
        if (p == null || p.tipo() == null) {
            throw new ReglaDeNegocioViolada("PUBLICO_INCOMPLETO", "Indique el público objetivo de la actividad.");
        }
        TipoDePublico tipo;
        try {
            tipo = TipoDePublico.valueOf(p.tipo());
        } catch (IllegalArgumentException e) {
            throw new ReglaDeNegocioViolada("PUBLICO_INCOMPLETO", "Tipo de público desconocido.");
        }
        return new PublicoObjetivo(tipo,
                p.cargoIds() == null ? Set.of() : new HashSet<>(p.cargoIds()),
                p.areas() == null ? Set.of() : new HashSet<>(p.areas()),
                p.empleadoIds() == null ? Set.of()
                        : p.empleadoIds().stream().map(EmpleadoId::de).collect(Collectors.toSet()));
    }

    static TipoDePlan plan(String plan) {
        try {
            return TipoDePlan.valueOf(plan);
        } catch (IllegalArgumentException | NullPointerException e) {
            throw new ReglaDeNegocioViolada("PLAN_DESCONOCIDO", "El plan es SST o TALENTO_HUMANO.");
        }
    }

    /** Paso 6, FE-01 · a quiénes alcanzaría, antes de crear. */
    @PostMapping("/actividades/vista-previa-destinatarios")
    public List<EmpleadoDto> vistaPrevia(@RequestBody PublicoDto publico) {
        return programar.vistaPrevia(publico(publico)).stream().map(EmpleadoDto::de).toList();
    }

    public record PeticionActividad(String nombre, String descripcion, String plan, Integer anio, PublicoDto publico,
                                    List<Integer> meses, LocalTime horaInicio, LocalTime horaFin) {}

    public record RespuestaProgramada(ActividadDto actividad, List<SesionDto> sesiones, int destinatarios,
                                      List<Integer> mesesHistoricos) {}

    @PostMapping("/actividades")
    @ResponseStatus(HttpStatus.CREATED)
    public RespuestaProgramada programar(@RequestBody PeticionActividad p, HttpServletRequest http) {
        ProgramarActividad.Resultado r = programar.programar(new ProgramarActividad.Peticion(p.nombre(),
                p.descripcion(), plan(p.plan()), p.anio() == null ? reloj.hoy().getYear() : p.anio(),
                publico(p.publico()), p.meses() == null ? Set.of() : new HashSet<>(p.meses()), p.horaInicio(),
                p.horaFin()), actor(http));
        return new RespuestaProgramada(ActividadDto.de(r.actividad()), r.sesiones().stream().map(this::sesion).toList(),
                r.destinatarios(), r.mesesHistoricos());
    }

    public record PeticionMeses(List<Integer> meses) {}

    /** FA-02. */
    @PostMapping("/actividades/{id}/reprogramacion")
    public RespuestaProgramada reprogramar(@PathVariable long id, @RequestBody PeticionMeses p, HttpServletRequest http) {
        ProgramarActividad.Resultado r = programar.reprogramar(id,
                p.meses() == null ? Set.of() : new HashSet<>(p.meses()), actor(http));
        return new RespuestaProgramada(ActividadDto.de(r.actividad()), r.sesiones().stream().map(this::sesion).toList(),
                r.destinatarios(), List.of());
    }

    // ==================================================================
    // CU-072 · calendario
    // ==================================================================

    public record ActividadDelCalendarioDto(ActividadDto actividad, List<SesionDto> sesiones) {}

    @GetMapping("/actividades")
    public List<ActividadDelCalendarioDto> calendario(@RequestParam String plan, @RequestParam int anio) {
        return calendario.delPlan(plan(plan), anio).stream()
                .map(a -> new ActividadDelCalendarioDto(ActividadDto.de(a.actividad()),
                        a.sesiones().stream().map(this::sesion).toList()))
                .toList();
    }

    public record DetalleDeActividadDto(ActividadDto actividad, List<SesionDto> sesiones,
                                        List<EmpleadoDto> destinatarios, CuestionarioDto cuestionario) {}

    @GetMapping("/actividades/{id}")
    public DetalleDeActividadDto detalle(@PathVariable long id) {
        ConsultarCalendario.DetalleDeActividad d = calendario.detalle(id);
        return new DetalleDeActividadDto(ActividadDto.de(d.actividad()), d.sesiones().stream().map(this::sesion).toList(),
                d.destinatarios().stream().map(EmpleadoDto::de).toList(),
                d.cuestionario().map(c -> CuestionarioDto.de(c, true)).orElse(null));
    }

    // ==================================================================
    // CU-076 · cuestionario
    // ==================================================================

    public record PreguntaPeticion(String enunciado, List<String> opciones, Integer indiceCorrecta) {}

    public record PeticionCuestionario(BigDecimal puntajeMinimo, List<PreguntaPeticion> preguntas) {
        List<PreguntaNueva> comoPreguntas() {
            return preguntas == null ? List.of() : preguntas.stream()
                    .map(p -> new PreguntaNueva(p.enunciado(), p.opciones(), p.indiceCorrecta())).toList();
        }
    }

    @GetMapping("/actividades/{id}/cuestionario")
    public ResponseEntity<CuestionarioDto> cuestionario(@PathVariable long id) {
        return cuestionario.vigenteDeActividad(id).map(c -> ResponseEntity.ok(CuestionarioDto.de(c, true)))
                .orElseGet(() -> ResponseEntity.noContent().build());
    }

    @PutMapping("/actividades/{id}/cuestionario")
    public CuestionarioDto guardarCuestionario(@PathVariable long id, @RequestBody PeticionCuestionario p,
                                               HttpServletRequest http) {
        return CuestionarioDto.de(cuestionario.guardarDeActividad(id, p.puntajeMinimo(), p.comoPreguntas(),
                actor(http)), true);
    }

    /** FA-01 · dejar la capacitación sin cuestionario. */
    @PostMapping("/actividades/{id}/cuestionario/retiro")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void retirarCuestionario(@PathVariable long id, HttpServletRequest http) {
        cuestionario.retirarDeActividad(id, actor(http));
    }

    // ==================================================================
    // Sesión: fecha, QR (CU-073), convocatoria (CU-074), resultados (CU-078)
    // ==================================================================

    public record PeticionFecha(LocalDate fecha, LocalTime horaInicio, LocalTime horaFin) {}

    @GetMapping("/sesiones/{id}")
    public SesionDto sesion(@PathVariable long id) {
        return sesion(sesiones.sesion(id));
    }

    @PutMapping("/sesiones/{id}/fecha")
    public SesionDto fijarFecha(@PathVariable long id, @RequestBody PeticionFecha p, HttpServletRequest http) {
        return sesion(sesiones.fijarFecha(id, p.fecha(), p.horaInicio(), p.horaFin(), actor(http)));
    }

    /** CU-073 · la imagen del QR vigente, para proyectarla o imprimirla. */
    @GetMapping(value = "/sesiones/{id}/qr", produces = MediaType.IMAGE_PNG_VALUE)
    public ResponseEntity<byte[]> qr(@PathVariable long id) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).contentType(MediaType.IMAGE_PNG)
                .body(sesiones.codigo(id).png());
    }

    /** CU-073 FA-01. */
    @PostMapping("/sesiones/{id}/qr/regeneracion")
    public SesionDto regenerarQr(@PathVariable long id, HttpServletRequest http) {
        return sesion(sesiones.regenerarQr(id, actor(http)));
    }

    public record EnvioDto(long id, String tipo, EmpleadoDto empleado, String notificacion, String correo,
                           String detalle, Instant enviadaEn, boolean porLaTareaProgramada) {
        static EnvioDto de(ConvocarSesion.Envio e) {
            var c = e.convocatoria();
            return new EnvioDto(c.id(), c.tipo().name(), EmpleadoDto.de(e.empleado()), c.notificacion().name(),
                    c.correo().name(), c.detalle(), c.enviadaEn(), c.enviadaPor() == null);
        }
    }

    public record RespuestaConvocatoria(int convocadosEnTotal, List<EnvioDto> enviosDeEstaVez) {}

    @PostMapping("/sesiones/{id}/convocatoria")
    public RespuestaConvocatoria convocar(@PathVariable long id, HttpServletRequest http) {
        ConvocarSesion.ResultadoDeConvocatoria r = convocar.convocar(id, actor(http));
        return new RespuestaConvocatoria(r.convocadosEnTotal(), r.enviosDeEstaVez().stream().map(EnvioDto::de).toList());
    }

    /** FA-01 · mismo QR. */
    @PostMapping("/sesiones/{id}/convocatoria/{empleadoId}/reenvio")
    public EnvioDto reenviar(@PathVariable long id, @PathVariable long empleadoId, HttpServletRequest http) {
        return EnvioDto.de(convocar.reenviar(id, EmpleadoId.de(empleadoId), actor(http)));
    }

    /** Criterio 3 · todos los envíos con su resultado. */
    @GetMapping("/sesiones/{id}/convocatorias")
    public List<EnvioDto> envios(@PathVariable long id) {
        return convocar.envios(id).stream().map(EnvioDto::de).toList();
    }

    public record AsistenteDto(AsistenciaDto asistencia, EmpleadoDto empleado) {}

    public record ResultadosDeSesionDto(SesionDto sesion, ActividadDto actividad, List<AsistenteDto> asistentes,
                                        List<EmpleadoDto> convocadosSinAsistencia, CuestionarioDto cuestionario) {}

    /** CU-078 pasos 1 a 3, FE-01. */
    @GetMapping("/sesiones/{id}/asistencias")
    public ResultadosDeSesionDto asistencias(@PathVariable long id) {
        ConsultarResultados.ResultadosDeSesion r = resultados.deSesion(id);
        return new ResultadosDeSesionDto(sesion(r.sesion()), ActividadDto.de(r.actividad()),
                r.asistentes().stream().map(a -> new AsistenteDto(AsistenciaDto.de(a.asistencia()),
                        EmpleadoDto.de(a.empleado()))).toList(),
                r.convocadosSinAsistencia().stream().map(EmpleadoDto::de).toList(),
                r.cuestionario().map(c -> CuestionarioDto.de(c, true)).orElse(null));
    }

    public record RespuestasDto(AsistenteDto asistente, CuestionarioDto cuestionario,
                                java.util.Map<Long, Long> respuestas) {}

    /** CU-078 paso 4 · contra la versión respondida, con la respuesta correcta. */
    @GetMapping("/asistencias/{id}/respuestas")
    public RespuestasDto respuestas(@PathVariable long id) {
        ConsultarResultados.DetalleDeRespuestas d = resultados.respuestas(id);
        return new RespuestasDto(new AsistenteDto(AsistenciaDto.de(d.asistente().asistencia()),
                EmpleadoDto.de(d.asistente().empleado())), CuestionarioDto.de(d.cuestionario(), true), d.respuestas());
    }

    // ==================================================================
    // CU-079 · asistencia manual
    // ==================================================================

    public record PeticionAsistenciaManual(List<Long> empleadoIds, String motivo) {}

    public record ResultadoManualDto(long empleadoId, String nombre, String desenlace, AsistenciaDto asistencia) {}

    @PostMapping("/sesiones/{id}/asistencias-manuales")
    public List<ResultadoManualDto> registrarManual(@PathVariable long id, @RequestBody PeticionAsistenciaManual p,
                                                    HttpServletRequest http) {
        List<EmpleadoId> ids = p.empleadoIds() == null ? List.of() : p.empleadoIds().stream().map(EmpleadoId::de).toList();
        return manual.registrar(id, ids, p.motivo(), actor(http)).stream()
                .map(r -> new ResultadoManualDto(r.empleadoId().valor(), r.nombre(), r.desenlace().name(),
                        AsistenciaDto.de(r.asistencia()))).toList();
    }

    // ==================================================================
    // CU-080 · evidencias y observaciones
    // ==================================================================

    @GetMapping("/sesiones/{id}/evidencias")
    public List<EvidenciaDto> evidencias(@PathVariable long id,
                                         @RequestParam(defaultValue = "false") boolean incluirRetiradas) {
        return evidencias.deSesion(id, incluirRetiradas).stream().map(EvidenciaDto::de).toList();
    }

    @PostMapping(value = "/sesiones/{id}/evidencias", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public EvidenciaDto cargarEvidencia(@PathVariable long id, @RequestParam MultipartFile archivo,
                                        @RequestParam(required = false) String descripcion, HttpServletRequest http) {
        return EvidenciaDto.de(evidencias.cargar(id, archivo.getOriginalFilename(), bytes(archivo), descripcion,
                actor(http)));
    }

    @PostMapping("/evidencias/{id}/retiro")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void retirarEvidencia(@PathVariable long id, HttpServletRequest http) {
        evidencias.retirar(id, actor(http));
    }

    @GetMapping("/evidencias/{id}/descargar")
    public ResponseEntity<byte[]> descargarEvidencia(@PathVariable long id, HttpServletRequest http) {
        GestionarEvidencias.Descarga d = evidencias.descargar(id, actor(http));
        return archivo(d.evidencia().archivo().nombreOriginal(), d.evidencia().archivo().formato(), d.contenido());
    }

    public record PeticionObservaciones(String observaciones) {}

    @PutMapping("/sesiones/{id}/observaciones")
    public SesionDto observaciones(@PathVariable long id, @RequestBody PeticionObservaciones p, HttpServletRequest http) {
        return sesion(sesiones.registrarObservaciones(id, p.observaciones(), actor(http)));
    }

    // ==================================================================
    // CU-083 · ejecución del plan
    // ==================================================================

    public record SesionDelPlanDto(ActividadDto actividad, SesionDto sesion, String situacion) {}

    public record EjecucionDto(String plan, int anio, int mesDesde, int mesHasta, int programadas, int ejecutadas,
                               int pendientes, int vencidasSinEjecutar, BigDecimal porcentaje,
                               List<SesionDelPlanDto> sesiones) {}

    /** FA-01 · {@code mes} o {@code trimestre}; sin ninguno, el año completo. */
    @GetMapping("/ejecucion")
    public EjecucionDto ejecucion(@RequestParam String plan, @RequestParam int anio,
                                  @RequestParam(required = false) Integer mes,
                                  @RequestParam(required = false) Integer trimestre) {
        Periodo periodo = mes != null ? Periodo.mes(anio, mes)
                : trimestre != null ? Periodo.trimestre(anio, trimestre) : Periodo.anio(anio);
        ConsultarEjecucionDelPlan.Ejecucion e = ejecucion.consultar(plan(plan), periodo);
        return new EjecucionDto(e.plan().name(), periodo.anio(), periodo.mesDesde(), periodo.mesHasta(),
                e.indicador().programadas(), e.indicador().ejecutadas(), e.indicador().pendientes(),
                e.indicador().vencidasSinEjecutar(), e.indicador().porcentaje().orElse(null),
                e.sesiones().stream().map(s -> new SesionDelPlanDto(ActividadDto.de(s.actividad()), sesion(s.sesion()),
                        s.situacion().name())).toList());
    }

    /** Escotilla operativa: ejecuta a mano la tarea de las 6 a. m. (DEC-205). */
    @PostMapping("/verificaciones")
    public CapacitacionesProgramada.Resumen verificar(HttpServletRequest http) {
        return tarea.ejecutar(actor(http));
    }

    // ==================================================================

    static byte[] bytes(MultipartFile archivo) {
        try {
            return archivo.getBytes();
        } catch (IOException e) {
            throw new UncheckedIOException("No se pudo leer el archivo recibido", e);
        }
    }

    static ResponseEntity<byte[]> archivo(String nombre, String formato, byte[] contenido) {
        MediaType tipo = switch (formato) {
            case "PDF" -> MediaType.APPLICATION_PDF;
            case "JPG" -> MediaType.IMAGE_JPEG;
            case "PNG" -> MediaType.IMAGE_PNG;
            default -> MediaType.APPLICATION_OCTET_STREAM;
        };
        return ResponseEntity.ok().contentType(tipo)
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename(nombre,
                        java.nio.charset.StandardCharsets.UTF_8).build().toString())
                .body(contenido);
    }
}
