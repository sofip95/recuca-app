package co.recuca.seguridad.aplicacion.puerto;

import co.recuca.seguridad.dominio.ContrasenaEnClaro;
import co.recuca.seguridad.dominio.ContrasenaHash;

/**
 * Función de derivación de clave con sal (RF-USR-08).
 *
 * <p>Es un puerto y no una llamada directa a BCrypt porque el algoritmo va a
 * cambiar: bcrypt hoy, Argon2id cuando se decida, y con el tiempo el factor de
 * coste hay que subirlo. Detrás de un puerto eso es sustituir un adaptador; con
 * la llamada esparcida por los casos de uso, es una migración.</p>
 */
public interface CifradorDeContrasenas {

    ContrasenaHash cifrar(ContrasenaEnClaro contrasena);

    /**
     * Comparación en tiempo constante. La implementación NUNCA debe descifrar el
     * hash ni comparar cadenas con {@code equals}: una comparación que sale
     * antes al primer carácter distinto filtra información por el tiempo que
     * tarda en responder.
     */
    boolean coincide(ContrasenaEnClaro contrasena, ContrasenaHash hash);
}
