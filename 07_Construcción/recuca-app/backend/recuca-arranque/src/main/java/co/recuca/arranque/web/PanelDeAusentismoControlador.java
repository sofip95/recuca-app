package co.recuca.arranque.web;

import co.recuca.compartido.dominio.RecursoNoEncontrado;
import co.recuca.novedades.aplicacion.casodeuso.BuscarEmpleadoActivoPorCedula;
import co.recuca.novedades.aplicacion.casodeuso.ConsultarAusentesDelDia;
import co.recuca.novedades.aplicacion.casodeuso.ConsultarCalendarioGeneralMensual;
import co.recuca.novedades.aplicacion.casodeuso.ConsultarConsolidadoGeneralMensual;
import co.recuca.novedades.aplicacion.casodeuso.ConsultarMarcacionesDelDia;
import co.recuca.novedades.aplicacion.casodeuso.ConsultarPanelDeIndicadoresDeAusentismo;
import co.recuca.novedades.aplicacion.casodeuso.ExportarCaracterizacionDeAusentismo;
import co.recuca.novedades.aplicacion.puerto.ActorDeLaOperacion;
import co.recuca.novedades.aplicacion.puerto.BusquedaDeEmpleadoActivo;
import co.recuca.novedades.aplicacion.puerto.NovedadRepositorio;
import co.recuca.seguridad.dominio.CuentaAcceso;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneId;
import java.util.List;

/** CU-042 (buscar), CU-047 (panel), CU-048 (ausentes del día), CU-053 (consolidado). Solo administrador. */
@RestController
@RequestMapping("/api/ausentismo")
@PreAuthorize("hasRole('ADMINISTRADOR')")
public class PanelDeAusentismoControlador {

    private static final ZoneId ZONA_DEL_NEGOCIO = ZoneId.of("America/Bogota");

    private final BuscarEmpleadoActivoPorCedula buscarEmpleado;
    private final ConsultarPanelDeIndicadoresDeAusentismo panel;
    private final ConsultarAusentesDelDia ausentes;
    private final ConsultarConsolidadoGeneralMensual consolidado;
    private final ConsultarCalendarioGeneralMensual calendarioGeneral;
    private final ConsultarMarcacionesDelDia marcacionesDelDia;
    private final ExportarCaracterizacionDeAusentismo caracterizacion;

    public PanelDeAusentismoControlador(BuscarEmpleadoActivoPorCedula buscarEmpleado,
                                        ConsultarPanelDeIndicadoresDeAusentismo panel,
                                        ConsultarAusentesDelDia ausentes,
                                        ConsultarConsolidadoGeneralMensual consolidado,
                                        ConsultarCalendarioGeneralMensual calendarioGeneral,
                                        ConsultarMarcacionesDelDia marcacionesDelDia,
                                        ExportarCaracterizacionDeAusentismo caracterizacion) {
        this.buscarEmpleado = buscarEmpleado;
        this.panel = panel;
        this.ausentes = ausentes;
        this.consolidado = consolidado;
        this.calendarioGeneral = calendarioGeneral;
        this.marcacionesDelDia = marcacionesDelDia;
        this.caracterizacion = caracterizacion;
    }

    private static ActorDeLaOperacion actor(HttpServletRequest http) {
        CuentaAcceso cuenta = (CuentaAcceso) http.getAttribute(FiltroDeSesion.ATRIBUTO_CUENTA);
        return ActorDeLaOperacion.de(cuenta.id().orElseThrow(), cuenta.rol().name(), cuenta.esDeRespaldo());
    }

    public record RespuestaEmpleado(long id, String nombreCompleto, boolean retirado) {
        static RespuestaEmpleado de(BusquedaDeEmpleadoActivo.Resultado r) {
            return new RespuestaEmpleado(r.id().valor(), r.nombreCompleto(), r.retirado());
        }
    }

    /** CU-042. FE-01: 404 si la cédula no coincide con ningún empleado, activo o retirado. */
    @GetMapping("/empleados")
    public RespuestaEmpleado buscarPorCedula(@RequestParam String cedula) {
        return buscarEmpleado.ejecutar(cedula).map(RespuestaEmpleado::de).orElseThrow(
                () -> new RecursoNoEncontrado("Ninguna cédula activa ni retirada coincide (CU-042 FE-01)."));
    }

    /** CU-047. */
    @GetMapping("/panel-de-indicadores")
    public NovedadRepositorio.ResumenDeIndicadores panel(@RequestParam LocalDate desde, @RequestParam LocalDate hasta,
                                                         @RequestParam(required = false) Long cargoId,
                                                         @RequestParam(required = false) String area) {
        return panel.ejecutar(desde, hasta, cargoId, area);
    }

    public record RespuestaAusente(long id, long empleadoId, String tipo, LocalDate fechaInicio,
                                   LocalDate fechaFin) {
        static RespuestaAusente de(co.recuca.novedades.dominio.NovedadDeAusentismo n) {
            return new RespuestaAusente(n.id().orElseThrow().valor(), n.empleadoId().valor(), n.tipo().name(),
                    n.fechaInicio(), n.fechaFin());
        }
    }

    /** CU-048 · {@code fecha} sin parámetro = hoy. */
    @GetMapping("/ausentes-del-dia")
    public List<RespuestaAusente> ausentesDelDia(@RequestParam(required = false) LocalDate fecha) {
        return ausentes.ejecutar(fecha).stream().map(RespuestaAusente::de).toList();
    }

    public record RespuestaFilaConsolidado(long empleadoId, String nombreCompleto, String cargo, String area,
                                           long diasConMarcacion, long diasCubiertosPorNovedades) {
        static RespuestaFilaConsolidado de(ConsultarConsolidadoGeneralMensual.Fila f) {
            return new RespuestaFilaConsolidado(f.empleado().id().valor(), f.empleado().nombreCompleto(),
                    f.empleado().cargo(), f.empleado().area(), f.diasConMarcacion(), f.diasCubiertosPorNovedades());
        }
    }

    /** CU-053 · {@code mes} en formato AAAA-MM; sin parámetro, el mes actual. */
    @GetMapping("/consolidado-general")
    public List<RespuestaFilaConsolidado> consolidadoGeneral(
            @RequestParam(required = false) String mes, @RequestParam(required = false) Long cargoId,
            @RequestParam(required = false) String area) {
        return consolidado.ejecutar(mes == null ? null : YearMonth.parse(mes), cargoId, area).stream()
                .map(RespuestaFilaConsolidado::de).toList();
    }

    public record RespuestaNovedadDelMes(long empleadoId, String nombreEmpleado, String tipo,
                                         LocalDate fechaInicio, LocalDate fechaFin, String estado) {
        static RespuestaNovedadDelMes de(ConsultarCalendarioGeneralMensual.NovedadDelMes n) {
            return new RespuestaNovedadDelMes(n.empleadoId(), n.nombreEmpleado(), n.tipo(), n.fechaInicio(),
                    n.fechaFin(), n.estado());
        }
    }

    /** Calendario general (DEC-167) · {@code mes} en formato AAAA-MM; sin parámetro, el mes actual. */
    @GetMapping("/calendario-general")
    public List<RespuestaNovedadDelMes> calendarioGeneral(@RequestParam(required = false) String mes) {
        return calendarioGeneral.ejecutar(mes == null ? null : YearMonth.parse(mes)).stream()
                .map(RespuestaNovedadDelMes::de).toList();
    }

    public record RespuestaMarcacionDelDia(long empleadoId, String nombreEmpleado, String tipo, String ocurridaEn,
                                           String origen) {
        static RespuestaMarcacionDelDia de(ConsultarMarcacionesDelDia.MarcacionDelDia m) {
            return new RespuestaMarcacionDelDia(m.empleadoId(), m.nombreEmpleado(), m.tipo(),
                    m.ocurridaEn().toString(), m.origen());
        }
    }

    /** Marcaciones del día en el panel general (M07) · {@code fecha} sin ella, hoy. */
    @GetMapping("/marcaciones-del-dia")
    public List<RespuestaMarcacionDelDia> marcacionesDelDia(@RequestParam(required = false) LocalDate fecha) {
        return marcacionesDelDia.ejecutar(fecha).stream().map(RespuestaMarcacionDelDia::de).toList();
    }

    /**
     * Exportar caracterización de ausentismo (RGH-008), a pedido directo de
     * Sofía · {@code anio} sin parámetro, el año en curso. 409
     * {@code SIN_NOVEDADES_EN_EL_ANIO} si ningún año tiene novedades aprobadas.
     */
    @GetMapping("/caracterizacion")
    public ResponseEntity<byte[]> caracterizacion(@RequestParam(required = false) Integer anio,
                                                  HttpServletRequest http) {
        LocalDate hoy = LocalDate.now(ZONA_DEL_NEGOCIO);
        int anioEfectivo = anio == null ? hoy.getYear() : anio;

        ExportarCaracterizacionDeAusentismo.Resultado resultado = caracterizacion.ejecutar(anioEfectivo, actor(http));
        byte[] archivo = LibroDeCaracterizacionDeAusentismo.armar(resultado, hoy);

        String nombre = "caracterizacion-ausentismo-" + anioEfectivo + ".xlsx";
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(
                        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename(nombre).build().toString())
                .body(archivo);
    }
}
