package co.recuca.arranque.web;

import co.recuca.compartido.dominio.EmpleadoId;
import co.recuca.seguridad.aplicacion.casodeuso.AprovisionarCuentasAdministradoras;
import co.recuca.seguridad.dominio.ContrasenaEnClaro;
import jakarta.validation.constraints.NotBlank;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

/**
 * CU-133 · Aprovisionar las cuentas administradoras.
 *
 * <p>Está abierto sin autenticación porque no puede ser de otro modo: es el
 * caso de uso que crea la primera cuenta, de modo que exigir una sesión previa
 * lo haría imposible de ejecutar. Lo que impide su abuso no es un permiso sino
 * el estado de la base: en cuanto existe una cuenta administradora principal, el
 * caso de uso rechaza toda invocación posterior, y el índice único parcial
 * {@code uq_cuenta_admin_principal} lo respalda a nivel de motor aunque alguien
 * modifique el código.</p>
 *
 * <p><b>Aun así, este endpoint debe quedar fuera del alcance de la red pública
 * durante la puesta en marcha</b> —cortafuegos o red interna—, porque quien lo
 * alcance antes que el administrador legítimo se convierte en el administrador.
 * La ventana es breve, pero existe entre el despliegue y el aprovisionamiento.</p>
 */
@RestController
@RequestMapping("/api/seguridad/aprovisionamiento")
public class AprovisionamientoControlador {

    private final AprovisionarCuentasAdministradoras aprovisionar;

    public AprovisionamientoControlador(AprovisionarCuentasAdministradoras aprovisionar) {
        this.aprovisionar = aprovisionar;
    }

    public record Peticion(long empleadoIdAdministrador,
                           @NotBlank String correoAdministrador,
                           @NotBlank String credencialInicialAdmin,
                           @NotBlank String correoRespaldo,
                           @NotBlank String credencialRespaldo) {}

    public record Respuesta(long cuentaAdministradorId, long cuentaRespaldoId) {}

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Respuesta ejecutar(@RequestBody Peticion cuerpo) {
        try (ContrasenaEnClaro credAdmin = ContrasenaEnClaro.deTextoDelBorde(cuerpo.credencialInicialAdmin());
             ContrasenaEnClaro credResp = ContrasenaEnClaro.deTextoDelBorde(cuerpo.credencialRespaldo())) {

            var resultado = aprovisionar.ejecutar(new AprovisionarCuentasAdministradoras.Peticion(
                    EmpleadoId.de(cuerpo.empleadoIdAdministrador()),
                    cuerpo.correoAdministrador(), credAdmin,
                    cuerpo.correoRespaldo(), credResp));

            return new Respuesta(
                    resultado.administradorPrincipal().id().orElseThrow().valor(),
                    resultado.respaldo().id().orElseThrow().valor());
        }
    }
}
