package co.recuca.arranque.web;

import co.recuca.documental.aplicacion.casodeuso.VerificarVencimientosDocumentales;
import co.recuca.documental.aplicacion.puerto.ActorDeLaOperacion;
import co.recuca.seguridad.dominio.CuentaAcceso;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * CU-030 · escotilla operativa: ejecutar la verificación de vencimientos
 * documentales ahora, sin esperar a la ventana programada de las 6 a. m.
 * (`VerificacionDeVencimientosDocumentalesProgramada`).
 *
 * <p>No lo pide ningún criterio de aceptación de CU-030 —el actor del caso
 * de uso es SYS—, pero un administrador necesita poder forzar la verificación
 * tras corregir en bloque varias fechas, sin esperar al día siguiente; es
 * además la única vía por la que esta escritura se puede probar por HTTP
 * conectada como {@code recuca_app} (DEC-133), ya que el disparador
 * programado no tiene una petición que interceptar.</p>
 */
@RestController
@RequestMapping("/api/documental/verificaciones-de-vencimiento")
public class VerificacionDeVencimientosControlador {

    private final VerificarVencimientosDocumentales verificar;

    public VerificacionDeVencimientosControlador(VerificarVencimientosDocumentales verificar) {
        this.verificar = verificar;
    }

    public record RespuestaVerificacion(int documentosEvaluados, int alertasEmitidas, int documentosConError) {
        static RespuestaVerificacion de(VerificarVencimientosDocumentales.Resultado r) {
            return new RespuestaVerificacion(r.documentosEvaluados(), r.alertasEmitidas(), r.documentosConError());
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
