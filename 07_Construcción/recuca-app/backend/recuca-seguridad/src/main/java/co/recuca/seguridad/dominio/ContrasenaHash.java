package co.recuca.seguridad.dominio;

import java.util.Objects;

/**
 * Hash de contraseña producido por una función de derivación de clave con sal
 * —bcrypt o Argon2id— (RF-USR-08). El dominio nunca lo calcula ni lo compara:
 * eso corresponde al puerto {@code CifradorDeContrasenas}. Aquí solo se
 * transporta, con {@code toString()} enmascarado por la misma razón que en
 * {@link ContrasenaEnClaro}.
 */
public record ContrasenaHash(String valor) {

    public ContrasenaHash {
        Objects.requireNonNull(valor, "El hash es obligatorio");
        if (valor.isBlank()) {
            throw new IllegalArgumentException("El hash no puede estar en blanco");
        }
    }

    @Override
    public String toString() {
        return "ContrasenaHash[oculto]";
    }
}
