package co.recuca.arranque.web;

import co.recuca.compartido.dominio.EmpleadoId;
import co.recuca.novedades.aplicacion.casodeuso.RadicarSolicitudDeAusentismo;
import co.recuca.novedades.aplicacion.casodeuso.ResolverSolicitudDeAusentismo;
import co.recuca.novedades.aplicacion.puerto.ActorDeLaOperacion;
import co.recuca.novedades.dominio.NovedadDeAusentismo;
import co.recuca.novedades.dominio.NovedadId;
import co.recuca.novedades.dominio.TipoDeNovedad;
import co.recuca.seguridad.dominio.CuentaAcceso;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/** CU-039 (empleado radica la suya) y CU-041 (administrador resuelve). */
@RestController
@RequestMapping("/api/ausentismo")
public class SolicitudDeAusentismoControlador {

    private final RadicarSolicitudDeAusentismo radicar;
    private final ResolverSolicitudDeAusentismo resolver;

    public SolicitudDeAusentismoControlador(RadicarSolicitudDeAusentismo radicar,
                                            ResolverSolicitudDeAusentismo resolver) {
        this.radicar = radicar;
        this.resolver = resolver;
    }

    public record PeticionRadicacion(TipoDeNovedad tipo, LocalDate fechaInicio, LocalDate fechaFin, String motivo,
                                     Boolean confirmarTraslape) {}

    public record PeticionAprobacion(BigDecimal diasHabiles, BigDecimal diasTotales,
                                     Boolean confirmarTraslape) {}

    public record PeticionRechazo(String motivo) {}

    public record RespuestaSolicitud(long id, long empleadoId, String tipo, LocalDate fechaInicio,
                                     LocalDate fechaFin, BigDecimal diasHabiles, BigDecimal diasTotales,
                                     String motivo, String estado, String origen, String motivoResolucion) {
        static RespuestaSolicitud de(NovedadDeAusentismo n) {
            return new RespuestaSolicitud(n.id().orElseThrow().valor(), n.empleadoId().valor(), n.tipo().name(),
                    n.fechaInicio(), n.fechaFin(), n.diasHabiles().orElse(null), n.diasTotales().orElse(null),
                    n.motivo().orElse(null), n.estado().name(), n.origen().name(),
                    n.motivoResolucion().orElse(null));
        }
    }

    /** CU-039 · el empleado sale de la sesión, no del cuerpo de la petición (DEC-089). */
    @PostMapping("/mi-ausentismo/solicitudes")
    @ResponseStatus(HttpStatus.CREATED)
    public RespuestaSolicitud radicar(@RequestBody PeticionRadicacion p, HttpServletRequest http) {
        CuentaAcceso cuenta = (CuentaAcceso) http.getAttribute(FiltroDeSesion.ATRIBUTO_CUENTA);
        EmpleadoId empleadoDeLaSesion = cuenta.empleadoId().orElseThrow();
        NovedadDeAusentismo n = radicar.ejecutar(empleadoDeLaSesion, p.tipo(), p.fechaInicio(), p.fechaFin(),
                p.motivo(), Boolean.TRUE.equals(p.confirmarTraslape()), actor(http));
        return RespuestaSolicitud.de(n);
    }

    /** CU-041 paso 1. */
    @GetMapping("/solicitudes/pendientes")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public List<RespuestaSolicitud> pendientes() {
        return resolver.pendientes().stream().map(RespuestaSolicitud::de).toList();
    }

    @GetMapping("/solicitudes/{id}")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public RespuestaSolicitud consultar(@PathVariable long id) {
        return RespuestaSolicitud.de(resolver.consultar(NovedadId.de(id)));
    }

    /** CU-041 paso 4. */
    @PostMapping("/solicitudes/{id}/aprobacion")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public RespuestaSolicitud aprobar(@PathVariable long id, @RequestBody PeticionAprobacion p,
                                      HttpServletRequest http) {
        return RespuestaSolicitud.de(resolver.aprobar(NovedadId.de(id), p.diasHabiles(), p.diasTotales(),
                Boolean.TRUE.equals(p.confirmarTraslape()), actor(http)));
    }

    /** CU-041 paso 5. */
    @PostMapping("/solicitudes/{id}/rechazo")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public RespuestaSolicitud rechazar(@PathVariable long id, @RequestBody PeticionRechazo p,
                                       HttpServletRequest http) {
        return RespuestaSolicitud.de(resolver.rechazar(NovedadId.de(id), p.motivo(), actor(http)));
    }

    private static ActorDeLaOperacion actor(HttpServletRequest http) {
        CuentaAcceso cuenta = (CuentaAcceso) http.getAttribute(FiltroDeSesion.ATRIBUTO_CUENTA);
        return ActorDeLaOperacion.de(cuenta.id().orElseThrow(), cuenta.rol().name(), cuenta.esDeRespaldo());
    }
}
