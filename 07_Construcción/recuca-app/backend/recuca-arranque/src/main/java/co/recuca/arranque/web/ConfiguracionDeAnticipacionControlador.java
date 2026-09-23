package co.recuca.arranque.web;

import co.recuca.compartido.dominio.HitosDeAnticipacion.Hito;
import co.recuca.notificaciones.aplicacion.casodeuso.ConfigurarAnticipacionDeAlertas;
import co.recuca.notificaciones.aplicacion.puerto.ActorDeLaOperacion;
import co.recuca.seguridad.dominio.CuentaAcceso;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** CU-121 · Configurar la anticipación de las alertas. Solo administrador. */
@RestController
@RequestMapping("/api/notificaciones/configuracion-de-anticipacion")
@PreAuthorize("hasRole('ADMINISTRADOR')")
public class ConfiguracionDeAnticipacionControlador {

    private final ConfigurarAnticipacionDeAlertas configurar;

    public ConfiguracionDeAnticipacionControlador(ConfigurarAnticipacionDeAlertas configurar) {
        this.configurar = configurar;
    }

    public record RespuestaHito(short cantidad, String unidad) {
        static RespuestaHito de(Hito h) {
            return new RespuestaHito(h.cantidad(), h.unidad());
        }
    }

    public record PeticionHitos(List<RespuestaHito> hitos) {}

    /** CU-121 paso 2. */
    @GetMapping
    public List<RespuestaHito> leer() {
        return configurar.leer().stream().map(RespuestaHito::de).toList();
    }

    /** CU-121 pasos 3 a 6. */
    @PutMapping
    public List<RespuestaHito> actualizar(@RequestBody PeticionHitos peticion, HttpServletRequest http) {
        List<Hito> nuevos = peticion.hitos() == null ? List.of()
                : peticion.hitos().stream().map(h -> new Hito(h.cantidad(), h.unidad())).toList();
        return configurar.actualizar(nuevos, actor(http)).stream().map(RespuestaHito::de).toList();
    }

    /** CU-121 FA-01 · restablecer un mes, quince días y ocho días. */
    @PostMapping("/restablecer")
    public List<RespuestaHito> restablecer(HttpServletRequest http) {
        return configurar.restablecerPorDefecto(actor(http)).stream().map(RespuestaHito::de).toList();
    }

    private static ActorDeLaOperacion actor(HttpServletRequest http) {
        CuentaAcceso cuenta = (CuentaAcceso) http.getAttribute(FiltroDeSesion.ATRIBUTO_CUENTA);
        return ActorDeLaOperacion.de(cuenta.id().orElseThrow(), cuenta.rol().name(), cuenta.esDeRespaldo());
    }
}
