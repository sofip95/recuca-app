package co.recuca.seguridad.aplicacion.puerto;

import java.time.Duration;

/**
 * Limitación de tasa de las operaciones que se pueden invocar sin autenticación
 * (CU-128 FE-05).
 *
 * <p>Sin ella, la pantalla de recuperación admite miles de solicitudes por
 * minuto. El daño no es que alguien entre —el enlace va al buzón del titular—
 * sino tres efectos más discretos: se puede inundar el buzón de una persona,
 * se puede agotar la cuota del proveedor de correo para todo el sistema, y se
 * puede sondear qué correos existen midiendo el tiempo de respuesta, que es
 * mayor cuando de verdad se emite un token.</p>
 *
 * <p>Se limita <b>por correo y por dirección de origen</b>, como pide el flujo:
 * solo por correo, quien ataca cambia de correo; solo por origen, quien ataca
 * cambia de red.</p>
 */
public interface LimitadorDeTasa {

    /**
     * @return true si la operación puede seguir adelante; false si excedió el cupo
     */
    boolean permitir(String clave, int maximo, Duration ventana);
}
