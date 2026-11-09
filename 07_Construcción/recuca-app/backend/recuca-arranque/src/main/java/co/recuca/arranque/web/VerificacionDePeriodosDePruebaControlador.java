package co.recuca.arranque.web;

import co.recuca.contratos.aplicacion.casodeuso.VerificarPeriodosDePruebaPorVencer;
import co.recuca.contratos.aplicacion.puerto.ActorDeLaOperacion;
import co.recuca.seguridad.dominio.CuentaAcceso;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Ampliación de CU-037 · escotilla operativa: ejecutar la verificación de
 * periodos de prueba por vencer ahora, sin esperar la ventana programada de
 * las 6 a. m. ({@code VerificacionDeVencimientosProgramada}). Espejo exacto
 * de {@link VerificacionDeVencimientosDeContratosControlador}, mismo
 * razonamiento, endpoint propio porque identifica un vencimiento distinto
 * del fin del contrato (mismo contrato, otra fecha).
 */
@RestController
@RequestMapping("/api/contratos/verificaciones-de-periodo-de-prueba")
public class VerificacionDePeriodosDePruebaControlador {

    private final VerificarPeriodosDePruebaPorVencer verificar;

    public VerificacionDePeriodosDePruebaControlador(VerificarPeriodosDePruebaPorVencer verificar) {
        this.verificar = verificar;
    }

    public record RespuestaVerificacion(int contratosEvaluados, int alertasEmitidas, int contratosConError) {
        static RespuestaVerificacion de(VerificarPeriodosDePruebaPorVencer.Resultado r) {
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
