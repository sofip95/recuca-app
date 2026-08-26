package co.recuca.arranque.web;

import co.recuca.compartido.dominio.CuentaAccesoId;
import co.recuca.seguridad.aplicacion.casodeuso.AutenticarCuenta;
import co.recuca.seguridad.aplicacion.casodeuso.CambiarContrasena;
import co.recuca.seguridad.aplicacion.casodeuso.CerrarSesion;
import co.recuca.seguridad.dominio.ContrasenaEnClaro;
import co.recuca.seguridad.dominio.CuentaAcceso;
import co.recuca.seguridad.dominio.TokenDeSesion;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.constraints.NotBlank;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;

/** Adaptador REST de M01. Traduce HTTP a casos de uso y nada más. */
@RestController
@RequestMapping("/api/seguridad")
public class SesionControlador {

    private final AutenticarCuenta autenticar;
    private final CerrarSesion cerrar;
    private final CambiarContrasena cambiar;

    public SesionControlador(AutenticarCuenta autenticar, CerrarSesion cerrar, CambiarContrasena cambiar) {
        this.autenticar = autenticar;
        this.cerrar = cerrar;
        this.cambiar = cambiar;
    }

    public record PeticionInicioSesion(@NotBlank String correo, @NotBlank String contrasena) {}

    public record RespuestaInicioSesion(String token, String tipoSesion, String rol,
                                        boolean debeCambiarContrasena, Instant expiraEn) {}

    /** CU-001 · Iniciar sesión. */
    @PostMapping("/sesiones")
    public RespuestaInicioSesion iniciar(@RequestBody PeticionInicioSesion cuerpo, HttpServletRequest http) {
        // try-with-resources: la contraseña se borra de memoria en cuanto se usa,
        // pase lo que pase con el caso de uso.
        try (ContrasenaEnClaro contrasena = ContrasenaEnClaro.deTextoDelBorde(cuerpo.contrasena())) {
            var respuesta = autenticar.ejecutar(new AutenticarCuenta.Peticion(
                    cuerpo.correo(), contrasena, http.getRemoteAddr()));
            return new RespuestaInicioSesion(
                    respuesta.token().valor(),
                    respuesta.tipoSesion().name(),
                    respuesta.rol().name(),
                    respuesta.debeCambiarContrasena(),
                    respuesta.expiraEn());
        }
    }

    /** CU-002 · Cerrar sesión (RF-USR-10). */
    @DeleteMapping("/sesiones/actual")
    public ResponseEntity<Void> cerrar(@RequestHeader("Authorization") String autorizacion) {
        cerrar.ejecutar(new TokenDeSesion(autorizacion.replaceFirst("^Bearer ", "")));
        return ResponseEntity.noContent().build();
    }

    public record PeticionCambioContrasena(@NotBlank String contrasenaActual,
                                           @NotBlank String contrasenaNueva) {}

    public record RespuestaCambioContrasena(boolean sesionElevadaAPlena) {}

    /**
     * CU-129 · Cambiar la contraseña propia (RF-USR-05, RF-USR-08, RF-USR-13).
     *
     * <p>Se admite en sesión restringida: es la única operación que RN-20 deja
     * pasar mientras el cambio obligatorio esté pendiente.</p>
     */
    @PostMapping("/contrasena")
    public RespuestaCambioContrasena cambiarContrasena(@RequestBody PeticionCambioContrasena cuerpo,
                                                       HttpServletRequest http) {
        CuentaAcceso cuenta = (CuentaAcceso) http.getAttribute(FiltroDeSesion.ATRIBUTO_CUENTA);
        CuentaAccesoId id = cuenta.id().orElseThrow();
        String huella = (String) http.getAttribute(FiltroDeSesion.ATRIBUTO_HUELLA_SESION);

        try (ContrasenaEnClaro actual = ContrasenaEnClaro.deTextoDelBorde(cuerpo.contrasenaActual());
             ContrasenaEnClaro nueva = ContrasenaEnClaro.deTextoDelBorde(cuerpo.contrasenaNueva())) {
            boolean elevada = cambiar.ejecutar(new CambiarContrasena.Peticion(id, actual, nueva, huella));
            return new RespuestaCambioContrasena(elevada);
        }
    }

    public record Yo(String correo, String rol, boolean debeCambiarContrasena) {}

    /** Identidad de la sesión en curso, para que el frontend sepa qué mostrar. */
    @GetMapping("/yo")
    public Yo yo(HttpServletRequest http) {
        CuentaAcceso cuenta = (CuentaAcceso) http.getAttribute(FiltroDeSesion.ATRIBUTO_CUENTA);
        return new Yo(cuenta.identificador().valor(), cuenta.rol().name(),
                cuenta.cambioObligatorioPendiente());
    }
}
