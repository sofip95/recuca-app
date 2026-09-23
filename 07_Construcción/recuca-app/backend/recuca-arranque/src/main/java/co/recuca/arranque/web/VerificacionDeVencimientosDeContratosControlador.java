package co.recuca.arranque.web;

import co.recuca.contratos.aplicacion.casodeuso.VerificarVencimientosDeContratos;
import co.recuca.contratos.aplicacion.puerto.ActorDeLaOperacion;
import co.recuca.seguridad.dominio.CuentaAcceso;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * CU-037 · escotilla operativa: ejecutar la verificación de vencimientos de
 * contratos ahora, sin esperar la ventana programada de las 6 a. m.
 * ({@code VerificacionDeVencimientosProgramada}). Espejo de {@code
 * VerificacionDeVencimientosControlador} (M03, CU-030): mismo razonamiento
 * —un administrador que corrigió varios contratos en bloque necesita poder
 * forzar la verificación, y es la única vía por la que esta escritura se
 * prueba por HTTP conectada como {@code recuca_app} (DEC-133)—, endpoint
 * separado del de M03 porque cada módulo se reejecuta por su cuenta.
 */
@RestController
@RequestMapping("/api/contratos/verificaciones-de-vencimiento")
public class VerificacionDeVencimientosDeContratosControlador {

    private final VerificarVencimientosDeContratos verificar;

    public VerificacionDeVencimientosDeContratosControlador(VerificarVencimientosDeContratos verificar) {
        this.verificar = verificar;
    }

    public record RespuestaVerificacion(int contratosEvaluados, int alertasEmitidas, int contratosConError) {
        static RespuestaVerificacion de(VerificarVencimientosDeContratos.Resultado r) {
            return new RespuestaVerificacion(r.contratosEvaluados(), r.alertasEmitidas(), r.contratosConError());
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
