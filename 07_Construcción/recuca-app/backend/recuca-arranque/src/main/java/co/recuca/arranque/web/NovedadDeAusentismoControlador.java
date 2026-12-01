package co.recuca.arranque.web;

import co.recuca.compartido.dominio.EmpleadoId;
import co.recuca.compartido.dominio.PeriodoLaboralId;
import co.recuca.novedades.aplicacion.casodeuso.AdjuntarSoporteDeNovedad;
import co.recuca.novedades.aplicacion.casodeuso.ConsultarCalendarioMensualDelEmpleado;
import co.recuca.novedades.aplicacion.casodeuso.ConsultarHistorialDeAusentismos;
import co.recuca.novedades.aplicacion.casodeuso.DescargarSoporteDeNovedad;
import co.recuca.novedades.aplicacion.casodeuso.RegistrarIncapacidad;
import co.recuca.novedades.aplicacion.casodeuso.RegistrarNovedadDeAusentismo;
import co.recuca.novedades.aplicacion.puerto.ActorDeLaOperacion;
import co.recuca.novedades.aplicacion.puerto.MarcacionesDelEmpleado;
import co.recuca.novedades.dominio.NovedadDeAusentismo;
import co.recuca.novedades.dominio.NovedadId;
import co.recuca.novedades.dominio.SoporteDeNovedad;
import co.recuca.novedades.dominio.TipoDeNovedad;
import co.recuca.seguridad.dominio.CuentaAcceso;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

/**
 * CU-040 (registrar), CU-043 (soporte), CU-044 (incapacidad), CU-049
 * (historial) y CU-051/CU-052 (calendario). Solo administrador: RF-AUS es
 * un módulo de ADM salvo CU-039 (radicar propia, en {@link
 * SolicitudDeAusentismoControlador}).
 */
@RestController
@RequestMapping("/api/ausentismo/empleados")
@PreAuthorize("hasRole('ADMINISTRADOR')")
public class NovedadDeAusentismoControlador {

    private final RegistrarNovedadDeAusentismo registrar;
    private final RegistrarIncapacidad registrarIncapacidad;
    private final AdjuntarSoporteDeNovedad adjuntarSoporte;
    private final ConsultarHistorialDeAusentismos historial;
    private final ConsultarCalendarioMensualDelEmpleado calendario;
    private final DescargarSoporteDeNovedad descargarSoporte;

    public NovedadDeAusentismoControlador(RegistrarNovedadDeAusentismo registrar,
                                          RegistrarIncapacidad registrarIncapacidad,
                                          AdjuntarSoporteDeNovedad adjuntarSoporte,
                                          ConsultarHistorialDeAusentismos historial,
                                          ConsultarCalendarioMensualDelEmpleado calendario,
                                          DescargarSoporteDeNovedad descargarSoporte) {
        this.registrar = registrar;
        this.registrarIncapacidad = registrarIncapacidad;
        this.adjuntarSoporte = adjuntarSoporte;
        this.historial = historial;
        this.calendario = calendario;
        this.descargarSoporte = descargarSoporte;
    }

    public record PeticionNovedad(TipoDeNovedad tipo, LocalDate fechaInicio, LocalDate fechaFin,
                                  BigDecimal diasHabiles, BigDecimal diasTotales, String motivo, boolean remunerada,
                                  boolean confirmarTraslape) {}

    public record PeticionIncapacidad(TipoDeNovedad tipo, LocalDate fechaInicio, LocalDate fechaFin,
                                      String entidadExpedidora, BigDecimal diasHabiles, BigDecimal diasTotales,
                                      String codigoEnfermedad, boolean remunerada, boolean confirmarTraslape) {}

    public record RespuestaNovedad(long id, long empleadoId, String tipo, LocalDate fechaInicio, LocalDate fechaFin,
                                   BigDecimal diasHabiles, BigDecimal diasTotales, String motivo, boolean remunerada,
                                   String entidadExpedidora, String estado, String origen, String motivoResolucion) {
        static RespuestaNovedad de(NovedadDeAusentismo n) {
            return new RespuestaNovedad(n.id().orElseThrow().valor(), n.empleadoId().valor(), n.tipo().name(),
                    n.fechaInicio(), n.fechaFin(), n.diasHabiles().orElse(null), n.diasTotales().orElse(null),
                    n.motivo().orElse(null), n.remunerada(), n.entidadExpedidora().orElse(null),
                    n.estado().name(), n.origen().name(), n.motivoResolucion().orElse(null));
        }
    }

    /** CU-040. */
    @PostMapping("/{empleadoId}/novedades")
    @ResponseStatus(HttpStatus.CREATED)
    public RespuestaNovedad registrar(@PathVariable long empleadoId, @RequestBody PeticionNovedad p,
                                      HttpServletRequest http) {
        NovedadDeAusentismo n = registrar.ejecutar(EmpleadoId.de(empleadoId), p.tipo(), p.fechaInicio(), p.fechaFin(),
                p.diasHabiles(), p.diasTotales(), p.motivo(), p.remunerada(), p.confirmarTraslape(), actor(http));
        return RespuestaNovedad.de(n);
    }

    /** CU-044. */
    @PostMapping("/{empleadoId}/incapacidades")
    @ResponseStatus(HttpStatus.CREATED)
    public RespuestaNovedad registrarIncapacidad(@PathVariable long empleadoId, @RequestBody PeticionIncapacidad p,
                                                 HttpServletRequest http) {
        NovedadDeAusentismo n = registrarIncapacidad.ejecutar(EmpleadoId.de(empleadoId), p.tipo(), p.fechaInicio(),
                p.fechaFin(), p.entidadExpedidora(), p.diasHabiles(), p.diasTotales(), p.codigoEnfermedad(),
                p.remunerada(), p.confirmarTraslape(), actor(http));
        return RespuestaNovedad.de(n);
    }

    /** CU-043. */
    @PostMapping(value = "/novedades/{novedadId}/soporte", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public SoporteDeNovedad adjuntarSoporte(@PathVariable long novedadId, @RequestParam MultipartFile archivo,
                                            @RequestParam String formato, HttpServletRequest http) {
        byte[] contenido;
        try {
            contenido = archivo.getBytes();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return adjuntarSoporte.ejecutar(NovedadId.de(novedadId), formato, archivo.getOriginalFilename(), contenido,
                actor(http));
    }

    /**
     * Descargar el soporte de una novedad (DEC-204, CU-117 paso 5) · sin
     * {@code numero}, el vigente. 404 si la novedad no tiene soporte. Auditado
     * ({@code SOPORTE_DE_NOVEDAD_DESCARGADO}).
     */
    @GetMapping("/novedades/{novedadId}/soporte/descargar")
    public ResponseEntity<byte[]> descargarSoporte(@PathVariable long novedadId,
                                                   @RequestParam(required = false) Integer numero,
                                                   HttpServletRequest http) {
        DescargarSoporteDeNovedad.Descarga d = descargarSoporte.ejecutar(NovedadId.de(novedadId), numero, actor(http));
        MediaType tipo = switch (d.soporte().archivo().formato()) {
            case "PDF" -> MediaType.APPLICATION_PDF;
            case "PNG" -> MediaType.IMAGE_PNG;
            case "JPG" -> MediaType.IMAGE_JPEG;
            default -> MediaType.APPLICATION_OCTET_STREAM;
        };
        return ResponseEntity.ok()
                .contentType(tipo)
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment()
                        .filename(d.soporte().archivo().nombreOriginal(), java.nio.charset.StandardCharsets.UTF_8)
                        .build().toString())
                .body(d.contenido());
    }

    /** CU-049. */
    @GetMapping("/{empleadoId}/historial")
    public List<RespuestaNovedad> historial(@PathVariable long empleadoId,
                                            @RequestParam(required = false) Long periodoLaboralId) {
        // DEC-207 · con periodoLaboralId, solo las de ese vínculo (CU-018).
        EmpleadoId empleado = EmpleadoId.de(empleadoId);
        return (periodoLaboralId == null ? historial.ejecutar(empleado)
                : historial.delPeriodo(empleado, PeriodoLaboralId.de(periodoLaboralId)))
                .stream().map(RespuestaNovedad::de).toList();
    }

    public record RespuestaCalendario(String mes, List<RespuestaNovedad> novedades,
                                      List<MarcacionesDelEmpleado.Marcacion> marcaciones) {}

    /** CU-051, CU-052 · {@code mes} en formato AAAA-MM; sin parámetro, el mes actual. */
    @GetMapping("/{empleadoId}/calendario")
    public RespuestaCalendario calendario(@PathVariable long empleadoId,
                                          @RequestParam(required = false) String mes) {
        ConsultarCalendarioMensualDelEmpleado.Calendario c = calendario.ejecutar(EmpleadoId.de(empleadoId),
                mes == null ? null : YearMonth.parse(mes));
        return new RespuestaCalendario(c.mes().toString(), c.novedades().stream().map(RespuestaNovedad::de).toList(),
                c.marcaciones());
    }

    private static ActorDeLaOperacion actor(HttpServletRequest http) {
        CuentaAcceso cuenta = (CuentaAcceso) http.getAttribute(FiltroDeSesion.ATRIBUTO_CUENTA);
        return ActorDeLaOperacion.de(cuenta.id().orElseThrow(), cuenta.rol().name(), cuenta.esDeRespaldo());
    }
}
