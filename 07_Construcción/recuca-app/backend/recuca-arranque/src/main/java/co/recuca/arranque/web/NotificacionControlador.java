package co.recuca.arranque.web;

import co.recuca.compartido.dominio.CuentaAccesoId;
import co.recuca.notificaciones.aplicacion.casodeuso.ConsultarBandejaDeNotificaciones;
import co.recuca.notificaciones.dominio.EstadoDeNotificacion;
import co.recuca.notificaciones.dominio.Notificacion;
import co.recuca.notificaciones.dominio.NotificacionId;
import co.recuca.notificaciones.dominio.TipoDeNotificacion;
import co.recuca.seguridad.dominio.CuentaAcceso;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.List;

/**
 * CU-120 · Consultar bandeja de notificaciones. Abierto a ambos roles: cada
 * quien consulta la suya, nunca la de otro (RN-09) — el mismo criterio que
 * {@code ConsultarFichaDeEmpleado.propia} (CU-010): el destinatario es el de
 * la sesión, no un parámetro que un cliente pudiera manipular. No hay
 * {@code @PreAuthorize} de rol aquí porque no hace falta distinguir ADM de
 * EMP, solo sesión válida.
 */
@RestController
@RequestMapping("/api/notificaciones")
public class NotificacionControlador {

    private final ConsultarBandejaDeNotificaciones bandeja;

    public NotificacionControlador(ConsultarBandejaDeNotificaciones bandeja) {
        this.bandeja = bandeja;
    }

    public record RespuestaNotificacion(long id, String tipo, String titulo, String descripcion,
                                        String origenEntidadTipo, Long origenEntidadId, String estado,
                                        String canal, Instant emitidaEn, Instant leidaEn) {
        static RespuestaNotificacion de(Notificacion n) {
            return new RespuestaNotificacion(n.id().orElseThrow().valor(), n.tipo().name(), n.titulo(),
                    n.descripcion().orElse(null), n.origenEntidadTipo().orElse(null),
                    n.origenEntidadId().orElse(null), n.estado().name(), n.canal().name(), n.emitidaEn(),
                    n.leidaEn().orElse(null));
        }
    }

    /** CU-120 pasos 1 y 2, FA-01 (filtro opcional por tipo o por estado). */
    @GetMapping
    public List<RespuestaNotificacion> bandeja(@RequestParam(required = false) TipoDeNotificacion tipo,
                                               @RequestParam(required = false) EstadoDeNotificacion estado,
                                               HttpServletRequest http) {
        return bandeja.bandeja(cuentaDeLaSesion(http), tipo, estado).stream().map(RespuestaNotificacion::de).toList();
    }

    /** CU-120 FA-03 · el indicador de pendientes. */
    @GetMapping("/no-leidas/contador")
    public long contarNoLeidas(HttpServletRequest http) {
        return bandeja.contarNoLeidas(cuentaDeLaSesion(http));
    }

    /** CU-120 pasos 3 y 4 · abrir marca como leída. */
    @PostMapping("/{id}/leida")
    public RespuestaNotificacion abrir(@PathVariable long id, HttpServletRequest http) {
        return RespuestaNotificacion.de(bandeja.abrir(NotificacionId.de(id), cuentaDeLaSesion(http)));
    }

    public record PeticionMarcarVarias(List<Long> ids) {}

    /** CU-120 FA-02 · marcar varias como leídas sin abrirlas una a una. */
    @PostMapping("/leidas")
    public int marcarVariasComoLeidas(@RequestBody PeticionMarcarVarias peticion, HttpServletRequest http) {
        List<NotificacionId> ids = peticion.ids() == null ? List.of()
                : peticion.ids().stream().map(NotificacionId::de).toList();
        return bandeja.marcarVariasComoLeidas(ids, cuentaDeLaSesion(http));
    }

    private static CuentaAccesoId cuentaDeLaSesion(HttpServletRequest http) {
        CuentaAcceso cuenta = (CuentaAcceso) http.getAttribute(FiltroDeSesion.ATRIBUTO_CUENTA);
        return cuenta.id().orElseThrow();
    }
}
