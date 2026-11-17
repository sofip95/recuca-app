package co.recuca.arranque.web;

import co.recuca.reportes.aplicacion.casodeuso.ConsultarDetalleDeNovedadDelReporte;
import co.recuca.reportes.aplicacion.casodeuso.GenerarReporteDeAsistencia;
import co.recuca.reportes.aplicacion.casodeuso.GenerarReporteDeAusentismos;
import co.recuca.reportes.aplicacion.puerto.LecturaDeAusentismos;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * M13 · CU-116 (asistencia y novedades) y CU-117 (ausentismos por periodo),
 * DEC-204. Solo administrador (RN-09: el empleado no accede por ninguna ruta).
 *
 * <p>Ningún endpoint exporta: CU-118-A no se construye, porque la
 * exportación que la empresa necesita ya la da la caracterización RGH-008
 * ({@code GET /api/ausentismo/caracterizacion}, DEC-196).</p>
 */
@RestController
@RequestMapping("/api/reportes")
@PreAuthorize("hasRole('ADMINISTRADOR')")
public class ReportesControlador {

    private final GenerarReporteDeAusentismos ausentismos;
    private final ConsultarDetalleDeNovedadDelReporte detalle;
    private final GenerarReporteDeAsistencia asistencia;

    public ReportesControlador(GenerarReporteDeAusentismos ausentismos, ConsultarDetalleDeNovedadDelReporte detalle,
                               GenerarReporteDeAsistencia asistencia) {
        this.ausentismos = ausentismos;
        this.detalle = detalle;
        this.asistencia = asistencia;
    }

    // ------------------------------------------------------------------
    // CU-117
    // ------------------------------------------------------------------

    public record RespuestaFilaDeAusentismo(long novedadId, long empleadoId, String nombreEmpleado, String cedula,
                                            String cargo, String area, String tipo, LocalDate fechaInicio,
                                            LocalDate fechaFin, BigDecimal diasHabiles, BigDecimal diasTotales,
                                            String estado, boolean remunerada, boolean tieneSoporte,
                                            boolean delPeriodoVigente) {
        static RespuestaFilaDeAusentismo de(LecturaDeAusentismos.FilaDeAusentismo f) {
            return new RespuestaFilaDeAusentismo(f.novedadId(), f.empleadoId(), f.nombreEmpleado(), f.cedula(),
                    f.cargo(), f.area(), f.tipo(), f.fechaInicio(), f.fechaFin(), f.diasHabiles(), f.diasTotales(),
                    f.estado(), f.remunerada(), f.tieneSoporte(), f.delPeriodoVigente());
        }
    }

    public record RespuestaReporteDeAusentismos(LocalDate desde, LocalDate hasta,
                                                List<RespuestaFilaDeAusentismo> filas,
                                                List<GenerarReporteDeAusentismos.TotalPorTipo> totalesPorTipo,
                                                GenerarReporteDeAusentismos.Totales totales, boolean sinNovedades) {}

    /**
     * CU-117 · {@code desde}/{@code hasta} obligatorios (409 {@code
     * RANGO_INCOHERENTE}, {@code RANGO_DEMASIADO_AMPLIO}). Filtros opcionales:
     * {@code tipo}, {@code causaMedica} (FA-01), {@code estado}, {@code
     * cargoId}, {@code area}, {@code empleadoId} e {@code
     * incluirPeriodosAnteriores} (RN-13).
     */
    @GetMapping("/ausentismos")
    public RespuestaReporteDeAusentismos ausentismos(
            @RequestParam LocalDate desde, @RequestParam LocalDate hasta,
            @RequestParam(required = false) String tipo,
            @RequestParam(defaultValue = "false") boolean causaMedica,
            @RequestParam(required = false) String estado,
            @RequestParam(required = false) Long cargoId,
            @RequestParam(required = false) String area,
            @RequestParam(required = false) Long empleadoId,
            @RequestParam(defaultValue = "false") boolean incluirPeriodosAnteriores) {
        GenerarReporteDeAusentismos.Reporte r = ausentismos.ejecutar(new GenerarReporteDeAusentismos.Peticion(
                desde, hasta, tipo, causaMedica, estado, cargoId, area, empleadoId, incluirPeriodosAnteriores));
        return new RespuestaReporteDeAusentismos(r.rango().desde(), r.rango().hasta(),
                r.filas().stream().map(RespuestaFilaDeAusentismo::de).toList(), r.totalesPorTipo(), r.totales(),
                r.sinNovedades());
    }

    public record RespuestaDetalleDeNovedad(RespuestaFilaDeAusentismo novedad, String motivo,
                                            String codigoEnfermedad, String entidadExpedidora, String origen,
                                            String motivoResolucion, Instant creadaEn,
                                            List<LecturaDeAusentismos.Soporte> soportes) {}

    /** CU-117 paso 5 · 404 si la novedad no existe. El soporte se descarga en M05. */
    @GetMapping("/ausentismos/{novedadId}")
    public RespuestaDetalleDeNovedad detalle(@PathVariable long novedadId) {
        LecturaDeAusentismos.DetalleDeNovedad d = detalle.ejecutar(novedadId);
        return new RespuestaDetalleDeNovedad(RespuestaFilaDeAusentismo.de(d.fila()), d.motivo(),
                d.codigoEnfermedad(), d.entidadExpedidora(), d.origen(), d.motivoResolucion(), d.creadaEn(),
                d.soportes());
    }

    // ------------------------------------------------------------------
    // CU-116
    // ------------------------------------------------------------------

    public record RespuestaFilaDeAsistencia(long empleadoId, String nombreCompleto, String cedula, Long cargoId,
                                            String cargo, String area, long diasConMarcacion,
                                            long diasCubiertosPorNovedades, Map<String, Long> diasPorTipo) {
        static RespuestaFilaDeAsistencia de(GenerarReporteDeAsistencia.FilaDeAsistencia f) {
            var e = f.empleado();
            return new RespuestaFilaDeAsistencia(e.id(), e.nombreCompleto(), e.cedula(), e.cargoId(), e.cargo(),
                    e.area(), f.diasConMarcacion(), f.diasCubiertosPorNovedades(), f.diasPorTipo());
        }
    }

    public record RespuestaReporteDeAsistencia(LocalDate desde, LocalDate hasta,
                                               List<RespuestaFilaDeAsistencia> filas,
                                               List<GenerarReporteDeAsistencia.TotalPorCargo> totalesPorCargo) {}

    /** CU-116 · {@code desde}/{@code hasta} obligatorios; {@code cargoId} y {@code area} opcionales (paso 3). */
    @GetMapping("/asistencia")
    public RespuestaReporteDeAsistencia asistencia(@RequestParam LocalDate desde, @RequestParam LocalDate hasta,
                                                   @RequestParam(required = false) Long cargoId,
                                                   @RequestParam(required = false) String area) {
        GenerarReporteDeAsistencia.Reporte r = asistencia.ejecutar(desde, hasta, cargoId, area);
        return new RespuestaReporteDeAsistencia(r.rango().desde(), r.rango().hasta(),
                r.filas().stream().map(RespuestaFilaDeAsistencia::de).toList(), r.totalesPorCargo());
    }
}
