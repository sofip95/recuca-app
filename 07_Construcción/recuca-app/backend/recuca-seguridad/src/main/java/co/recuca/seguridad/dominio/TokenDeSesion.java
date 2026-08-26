package co.recuca.seguridad.dominio;

import java.util.Objects;

/**
 * Token de sesión opaco, en claro. Se entrega al cliente UNA sola vez, al
 * iniciar sesión, y no vuelve a salir del servidor: lo que se guarda es su
 * huella SHA-256 (columna {@code token_hash char(64)}).
 *
 * <p>Guardar el token en claro convertiría un volcado de la tabla de sesiones en
 * suplantación inmediata de todas las sesiones abiertas. Con la huella, ese
 * volcado no sirve para entrar.</p>
 *
 * <p><b>Por qué token opaco y no JWT.</b> RF-USR-10 exige invalidar la sesión en
 * el servidor al cerrar sesión, y RF-USR-11 cerrar de inmediato las sesiones
 * activas al retirar al empleado. Un JWT autocontenido sigue siendo válido hasta
 * que expira, de modo que cumplir esos dos requisitos obligaría a mantener una
 * lista de revocados: exactamente la tabla de sesiones que el token opaco ya es,
 * pero con un token descifrable de propina. El MER lo resolvió con
 * {@code seguridad.sesion} y esta clase se limita a respetarlo.</p>
 */
public record TokenDeSesion(String valor) {

    public TokenDeSesion {
        Objects.requireNonNull(valor, "El token es obligatorio");
        if (valor.isBlank()) {
            throw new IllegalArgumentException("El token no puede estar en blanco");
        }
    }

    @Override
    public String toString() {
        return "TokenDeSesion[oculto]";
    }
}
