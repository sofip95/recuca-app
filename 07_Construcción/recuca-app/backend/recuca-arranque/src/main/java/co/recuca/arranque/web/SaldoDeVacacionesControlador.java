package co.recuca.arranque.web;

import co.recuca.compartido.dominio.EmpleadoId;
import co.recuca.novedades.aplicacion.casodeuso.AjustarSaldoDeVacaciones;
import co.recuca.novedades.aplicacion.puerto.ActorDeLaOperacion;
import co.recuca.novedades.dominio.SaldoDeVacaciones;
import co.recuca.seguridad.dominio.CuentaAcceso;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;

/** CU-045 · solo administrador (RN-09: el empleado no accede al saldo por ninguna vía). */
@RestController
@RequestMapping("/api/ausentismo/empleados/{empleadoId}/saldo-vacaciones")
@PreAuthorize("hasRole('ADMINISTRADOR')")
public class SaldoDeVacacionesControlador {

    private final AjustarSaldoDeVacaciones caso;

    public SaldoDeVacacionesControlador(AjustarSaldoDeVacaciones caso) {
        this.caso = caso;
    }

    public record RespuestaSaldo(long empleadoId, BigDecimal diasDisponibles, String observacion) {
        static RespuestaSaldo de(SaldoDeVacaciones s) {
            return new RespuestaSaldo(s.empleadoId().valor(), s.diasDisponibles(), s.observacion().orElse(null));
        }
    }

    public record PeticionAjuste(BigDecimal diasDisponibles, String observacion) {}

    @GetMapping
    public RespuestaSaldo consultar(@PathVariable long empleadoId) {
        return RespuestaSaldo.de(caso.consultar(EmpleadoId.de(empleadoId)));
    }

    @PutMapping
    public RespuestaSaldo ajustar(@PathVariable long empleadoId, @RequestBody PeticionAjuste p,
                                  HttpServletRequest http) {
        CuentaAcceso cuenta = (CuentaAcceso) http.getAttribute(FiltroDeSesion.ATRIBUTO_CUENTA);
        ActorDeLaOperacion actor = ActorDeLaOperacion.de(cuenta.id().orElseThrow(), cuenta.rol().name(),
                cuenta.esDeRespaldo());
        return RespuestaSaldo.de(caso.ajustar(EmpleadoId.de(empleadoId), p.diasDisponibles(), p.observacion(),
                actor));
    }
}
