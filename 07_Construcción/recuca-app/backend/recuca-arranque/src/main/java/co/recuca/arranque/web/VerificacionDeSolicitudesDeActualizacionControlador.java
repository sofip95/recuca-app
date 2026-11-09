package co.recuca.arranque.web;

import co.recuca.empleados.aplicacion.casodeuso.VerificarSolicitudesDeActualizacionAtrasadas;
import co.recuca.empleados.aplicacion.puerto.ActorDeLaOperacion;
import co.recuca.seguridad.dominio.CuentaAcceso;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Ampliación de CU-013/CU-030 · escotilla operativa: ejecutar la
 * verificación de solicitudes de actualización atrasadas ahora, sin esperar
 * a la ventana programada de las 6 a. m. ({@code VerificacionDeVencimientosProgramada}).
 * Mismo criterio exacto que {@link VerificacionDeVencimientosControlador}
 * (CU-030, M03): también la única vía por la que esta escritura se puede
 * probar por HTTP conectada como {@code recuca_app} (DEC-133).
 */
@RestController
@RequestMapping("/api/solicitudes/verificaciones-de-atraso")
public class VerificacionDeSolicitudesDeActualizacionControlador {

    private final VerificarSolicitudesDeActualizacionAtrasadas verificar;

    public VerificacionDeSolicitudesDeActualizacionControlador(VerificarSolicitudesDeActualizacionAtrasadas verificar) {
        this.verificar = verificar;
    }

    public record RespuestaVerificacion(int solicitudesEvaluadas, int alertasEmitidas, int solicitudesConError) {
        static RespuestaVerificacion de(VerificarSolicitudesDeActualizacionAtrasadas.Resultado r) {
            return new RespuestaVerificacion(r.solicitudesEvaluadas(), r.alertasEmitidas(), r.solicitudesConError());
        }
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public RespuestaVerificacion ejecutarAhora(HttpServletRequest http) {
        CuentaAcceso cuenta = (CuentaAcceso) http.getAttribute(FiltroDeSesion.ATRIBUTO_CUENTA);
        ActorDeLaOperacion actor = ActorDeLaOperacion.de(cuenta.id().orElseThrow(), cuenta.rol().name(),
                cuenta.esDeRespaldo());
        return RespuestaVerificacion.de(verificar.ejecutar(actor));
    }
}
