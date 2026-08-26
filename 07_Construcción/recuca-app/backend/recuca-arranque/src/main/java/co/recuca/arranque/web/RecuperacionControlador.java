package co.recuca.arranque.web;

import co.recuca.seguridad.aplicacion.casodeuso.RecuperarContrasena;
import co.recuca.seguridad.dominio.ContrasenaEnClaro;
import co.recuca.seguridad.dominio.TokenDeSesion;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.constraints.NotBlank;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

/**
 * CU-128 · Recuperar contraseña olvidada.
 *
 * <p>Sin autenticación, por definición: quien olvidó su contraseña no puede
 * iniciar sesión. Lo que protege este endpoint no es un permiso sino su propia
 * forma: <b>responde siempre lo mismo</b>, exista o no la cuenta.</p>
 */
@RestController
@RequestMapping("/api/seguridad/recuperacion")
public class RecuperacionControlador {

    private final RecuperarContrasena recuperar;

    public RecuperacionControlador(RecuperarContrasena recuperar) {
        this.recuperar = recuperar;
    }

    public record PeticionSolicitud(@NotBlank String correo) {}

    public record RespuestaSolicitud(String mensaje) {}

    /**
     * Paso 3: el mensaje es idéntico exista o no la cuenta, esté habilitada o no,
     * y llegue o no el correo. Cualquier variación convertiría esta pantalla en
     * un verificador de qué personas trabajan en la empresa.
     */
    @PostMapping
    public RespuestaSolicitud solicitar(@RequestBody PeticionSolicitud cuerpo, HttpServletRequest http) {
        recuperar.solicitar(cuerpo.correo(), http.getRemoteAddr());
        return new RespuestaSolicitud(
                "Si el correo corresponde a una cuenta, se envió un enlace de recuperación. "
                        + "El enlace vence en 30 minutos.");
    }

    public record PeticionRestablecer(@NotBlank String token, @NotBlank String contrasenaNueva) {}

    @PostMapping("/confirmacion")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void restablecer(@RequestBody PeticionRestablecer cuerpo, HttpServletRequest http) {
        try (ContrasenaEnClaro nueva = ContrasenaEnClaro.deTextoDelBorde(cuerpo.contrasenaNueva())) {
            recuperar.restablecer(new RecuperarContrasena.Restablecimiento(
                    new TokenDeSesion(cuerpo.token()), nueva, http.getRemoteAddr()));
        }
    }
}
