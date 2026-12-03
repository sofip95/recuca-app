package co.recuca.arranque.web;

import co.recuca.arranque.web.CapacitacionesControlador.PeticionCuestionario;
import co.recuca.arranque.web.CapacitacionesDto.CuestionarioDto;
import co.recuca.arranque.web.CapacitacionesDto.EmpleadoDto;
import co.recuca.capacitaciones.aplicacion.casodeuso.ConfigurarCuestionario;
import co.recuca.capacitaciones.aplicacion.casodeuso.ConsultarResultados;
import co.recuca.capacitaciones.aplicacion.casodeuso.GestionarInducciones;
import co.recuca.capacitaciones.aplicacion.casodeuso.RegistrarCapacitacionExterna;
import co.recuca.capacitaciones.aplicacion.casodeuso.RegistrarCapacitacionExterna.ArchivoRecibido;
import co.recuca.capacitaciones.dominio.CapacitacionExterna;
import co.recuca.capacitaciones.dominio.EstadoDeInduccion;
import co.recuca.capacitaciones.dominio.Induccion;
import co.recuca.capacitaciones.dominio.ResultadoDeInduccion;
import co.recuca.compartido.dominio.EmpleadoId;
import co.recuca.compartido.dominio.PeriodoLaboralId;
import co.recuca.compartido.dominio.ReglaDeNegocioViolada;
import jakarta.servlet.http.HttpServletRequest;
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
import org.springframework.web.multipart.MultipartHttpServletRequest;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static co.recuca.arranque.web.CapacitacionesControlador.actor;

/**
 * M09 · capacitaciones certificadas por terceros (CU-081), inducciones
 * (CU-082, lado del administrador) e histórico del empleado (CU-078 FA-01).
 * Solo administrador.
 */
@RestController
@RequestMapping("/api/capacitaciones")
@PreAuthorize("hasRole('ADMINISTRADOR')")
public class CapacitacionesExternasEInduccionesControlador {

    private final RegistrarCapacitacionExterna externas;
    private final GestionarInducciones inducciones;
    private final ConfigurarCuestionario cuestionario;
    private final ConsultarResultados resultados;

    public CapacitacionesExternasEInduccionesControlador(RegistrarCapacitacionExterna externas,
                                                         GestionarInducciones inducciones,
                                                         ConfigurarCuestionario cuestionario,
                                                         ConsultarResultados resultados) {
        this.externas = externas;
        this.inducciones = inducciones;
        this.cuestionario = cuestionario;
        this.resultados = resultados;
    }

    // ==================================================================
    // CU-081 · capacitación externa
    // ==================================================================

    public record ParticipanteDto(long empleadoId, EmpleadoDto empleado, boolean certificadoPropio,
                                  String nombreCertificado) {}

    public record ExternaDto(long id, String nombre, String entidadCertificadora, LocalDate fecha,
                             String certificadoGeneral, int participantes, List<ParticipanteDto> detalle) {
        static ExternaDto resumen(CapacitacionExterna c) {
            return new ExternaDto(c.id(), c.nombre(), c.entidadCertificadora(), c.fecha(),
                    c.certificadoGeneral() == null ? null : c.certificadoGeneral().nombreOriginal(),
                    c.participantes().size(), null);
        }
    }

    @GetMapping("/externas")
    public List<ExternaDto> listarExternas() {
        return externas.listar().stream().map(ExternaDto::resumen).toList();
    }

    @GetMapping("/externas/{id}")
    public ExternaDto externa(@PathVariable long id) {
        RegistrarCapacitacionExterna.Detalle d = externas.detalle(id);
        CapacitacionExterna c = d.capacitacion();
        return new ExternaDto(c.id(), c.nombre(), c.entidadCertificadora(), c.fecha(),
                c.certificadoGeneral() == null ? null : c.certificadoGeneral().nombreOriginal(),
                c.participantes().size(),
                d.participantes().stream().map(p -> new ParticipanteDto(p.participante().empleadoId().valor(),
                        EmpleadoDto.de(p.empleado()), p.participante().certificado() != null,
                        p.participante().certificado() == null ? null
                                : p.participante().certificado().nombreOriginal())).toList());
    }

    /**
     * Multipart: {@code nombre}, {@code entidad}, {@code fecha}, uno o más
     * {@code participantes}, {@code certificado} (general, opcional) y
     * {@code certificado_<empleadoId>} por participante (FA-01).
     */
    @PostMapping(value = "/externas", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public ExternaDto registrarExterna(@RequestParam String nombre, @RequestParam String entidad,
                                       @RequestParam LocalDate fecha,
                                       @RequestParam(required = false) List<Long> participantes,
                                       MultipartHttpServletRequest http) {
        MultipartFile general = http.getFile("certificado");
        Map<EmpleadoId, ArchivoRecibido> individuales = new LinkedHashMap<>();
        http.getFileMap().forEach((parte, archivo) -> {
            if (parte.startsWith("certificado_") && !archivo.isEmpty()) {
                long id;
                try {
                    id = Long.parseLong(parte.substring("certificado_".length()));
                } catch (NumberFormatException e) {
                    throw new ReglaDeNegocioViolada("CERTIFICADO_SIN_PARTICIPANTE", "Parte de archivo no reconocida.");
                }
                individuales.put(EmpleadoId.de(id), recibido(archivo));
            }
        });
        CapacitacionExterna c = externas.registrar(nombre, entidad, fecha,
                participantes == null ? List.of() : participantes.stream().map(EmpleadoId::de).toList(),
                general == null || general.isEmpty() ? null : recibido(general), individuales, actor(http));
        return externa(c.id());
    }

    /** El certificado de un participante (el propio o el general), o el general sin {@code empleadoId}. */
    @GetMapping("/externas/{id}/certificado")
    public ResponseEntity<byte[]> certificado(@PathVariable long id, @RequestParam(required = false) Long empleadoId,
                                              HttpServletRequest http) {
        RegistrarCapacitacionExterna.Certificado c = externas.certificado(id,
                empleadoId == null ? null : EmpleadoId.de(empleadoId), actor(http));
        return CapacitacionesControlador.archivo(c.archivo().nombreOriginal(), c.archivo().formato(), c.contenido());
    }

    private static ArchivoRecibido recibido(MultipartFile f) {
        return new ArchivoRecibido(f.getOriginalFilename(), CapacitacionesControlador.bytes(f));
    }

    // ==================================================================
    // CU-082 · inducciones (administrador)
    // ==================================================================

    public record InduccionDto(long id, String nombre, String urlContenido, String estado, Instant creadaEn) {
        static InduccionDto de(Induccion i) {
            return new InduccionDto(i.id(), i.nombre(), i.urlContenido(), i.estado().name(), i.creadaEn());
        }
    }

    public record ResumenInduccionDto(InduccionDto induccion, boolean tieneExamen, int presentadas, int pendientes) {}

    public record ResultadoInduccionDto(long id, long empleadoId, Instant presentadaEn, BigDecimal puntaje,
                                        Boolean apruebaMinimo, String origen, Long registradoPor,
                                        Long cuestionarioId, String motivoRegistroManual) {
        static ResultadoInduccionDto de(ResultadoDeInduccion r) {
            return new ResultadoInduccionDto(r.id(), r.empleadoId().valor(), r.presentadaEn(), r.puntaje(),
                    r.apruebaMinimo(), r.origen().name(), r.registradoPor() == null ? null : r.registradoPor().valor(),
                    r.cuestionarioId(), r.motivoRegistroManual());
        }
    }

    public record ResultadoConEmpleadoDto(ResultadoInduccionDto resultado, EmpleadoDto empleado) {}

    public record DetalleInduccionDto(InduccionDto induccion, CuestionarioDto examen,
                                      List<ResultadoConEmpleadoDto> resultados, List<EmpleadoDto> pendientes) {}

    public record PeticionInduccion(String nombre, String urlContenido, String estado) {}

    @GetMapping("/inducciones")
    public List<ResumenInduccionDto> inducciones() {
        return inducciones.listar().stream().map(r -> new ResumenInduccionDto(InduccionDto.de(r.induccion()),
                r.tieneExamen(), r.presentadas(), r.pendientes())).toList();
    }

    @PostMapping("/inducciones")
    @ResponseStatus(HttpStatus.CREATED)
    public InduccionDto crearInduccion(@RequestBody PeticionInduccion p, HttpServletRequest http) {
        return InduccionDto.de(inducciones.crear(p.nombre(), p.urlContenido(), actor(http)));
    }

    @GetMapping("/inducciones/{id}")
    public DetalleInduccionDto induccion(@PathVariable long id) {
        GestionarInducciones.DetalleDeInduccion d = inducciones.detalle(id);
        return new DetalleInduccionDto(InduccionDto.de(d.induccion()),
                d.examen().map(c -> CuestionarioDto.de(c, true)).orElse(null),
                d.resultados().stream().map(r -> new ResultadoConEmpleadoDto(ResultadoInduccionDto.de(r.resultado()),
                        EmpleadoDto.de(r.empleado()))).toList(),
                d.pendientes().stream().map(EmpleadoDto::de).toList());
    }

    @PutMapping("/inducciones/{id}")
    public InduccionDto modificarInduccion(@PathVariable long id, @RequestBody PeticionInduccion p,
                                           HttpServletRequest http) {
        EstadoDeInduccion estado;
        try {
            estado = p.estado() == null ? null : EstadoDeInduccion.valueOf(p.estado());
        } catch (IllegalArgumentException e) {
            throw new ReglaDeNegocioViolada("ESTADO_DESCONOCIDO", "El estado es ACTIVO o DESACTIVADO.");
        }
        return InduccionDto.de(inducciones.modificar(id, p.nombre(), p.urlContenido(), estado, actor(http)));
    }

    /** El examen de la inducción (DEC-205), mismo mecanismo versionado que CU-076. */
    @PutMapping("/inducciones/{id}/examen")
    public CuestionarioDto guardarExamen(@PathVariable long id, @RequestBody PeticionCuestionario p,
                                         HttpServletRequest http) {
        return CuestionarioDto.de(cuestionario.guardarDeInduccion(id, p.puntajeMinimo(), p.comoPreguntas(),
                actor(http)), true);
    }

    public record PeticionResultadoManual(Long empleadoId, BigDecimal puntaje, String motivo) {}

    /** FA-02 · inducción presencial. */
    @PostMapping("/inducciones/{id}/resultados-manuales")
    @ResponseStatus(HttpStatus.CREATED)
    public ResultadoInduccionDto registrarResultadoManual(@PathVariable long id,
                                                          @RequestBody PeticionResultadoManual p,
                                                          HttpServletRequest http) {
        if (p.empleadoId() == null) {
            throw new ReglaDeNegocioViolada("SIN_EMPLEADOS", "Seleccione el empleado.");
        }
        return ResultadoInduccionDto.de(inducciones.registrarManual(id, EmpleadoId.de(p.empleadoId()), p.puntaje(),
                p.motivo(), actor(http)));
    }

    // ==================================================================
    // CU-078 FA-01 · histórico del empleado (tarjeta de la ficha)
    // ==================================================================

    public record AsistenciaHistoricaDto(CapacitacionesDto.AsistenciaDto asistencia, long actividadId,
                                         String actividad, String plan, LocalDate fecha, int anio, int mes) {}

    public record InduccionHistoricaDto(InduccionDto induccion, ResultadoInduccionDto resultado) {}

    public record HistorialDto(EmpleadoDto empleado, List<AsistenciaHistoricaDto> asistencias,
                               List<ExternaDto> externas, List<InduccionHistoricaDto> inducciones) {}

    @GetMapping("/empleados/{empleadoId}/historial")
    public HistorialDto historial(@PathVariable long empleadoId,
                                  @RequestParam(defaultValue = "false") boolean incluirPeriodosAnteriores,
                                  @RequestParam(required = false) Long periodoLaboralId) {
        // DEC-207 · con periodoLaboralId, solo lo de ese vínculo (CU-018); manda sobre incluirPeriodosAnteriores.
        ConsultarResultados.Historial h = periodoLaboralId == null
                ? resultados.historial(EmpleadoId.de(empleadoId), incluirPeriodosAnteriores)
                : resultados.historialDelPeriodo(EmpleadoId.de(empleadoId), PeriodoLaboralId.de(periodoLaboralId));
        return new HistorialDto(EmpleadoDto.de(h.empleado()),
                h.asistencias().stream().map(a -> new AsistenciaHistoricaDto(
                        CapacitacionesDto.AsistenciaDto.de(a.asistencia()), a.actividad().id(), a.actividad().nombre(),
                        a.actividad().plan().name(), a.sesion().fecha(), a.sesion().anio(), a.sesion().mes())).toList(),
                h.externas().stream().map(ExternaDto::resumen).toList(),
                h.inducciones().stream().map(i -> new InduccionHistoricaDto(InduccionDto.de(i.induccion()),
                        ResultadoInduccionDto.de(i.resultado()))).toList());
    }
}
