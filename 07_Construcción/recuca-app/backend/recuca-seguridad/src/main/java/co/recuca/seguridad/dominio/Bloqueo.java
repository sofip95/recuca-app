package co.recuca.seguridad.dominio;

import java.time.Duration;
import java.time.Instant;

/**
 * Bloqueo temporal por intentos fallidos (RF-USR-09).
 *
 * <p>Los valores propuestos por el requisito —cinco intentos, quince minutos—
 * son el ajuste por defecto, no una constante del negocio: RF-USR-09 los declara
 * configurables. Viven aquí como valores por defecto y se pueden sustituir al
 * construir la política.</p>
 */
public record Bloqueo(int intentosFallidos, Instant bloqueadaHasta) {

    public static final int INTENTOS_POR_DEFECTO = 5;
    public static final Duration DURACION_POR_DEFECTO = Duration.ofMinutes(15);

    public static final Bloqueo LIMPIO = new Bloqueo(0, null);

    public Bloqueo {
        if (intentosFallidos < 0) {
            throw new IllegalArgumentException("Los intentos fallidos no pueden ser negativos");
        }
    }

    public boolean activoA(Instant instante) {
        return bloqueadaHasta != null && instante.isBefore(bloqueadaHasta);
    }

    /**
     * Registra un fallo. Si con este se alcanza el umbral, devuelve un bloqueo
     * activo; en caso contrario, solo incrementa el contador.
     */
    public Bloqueo conFallo(Instant ahora, int umbral, Duration duracion) {
        // Un bloqueo ya activo NO se prolonga con cada intento nuevo. Si se
        // prolongara, bastaría con teclear contraseñas erróneas cada pocos
        // minutos para dejar a alguien fuera de su cuenta de forma indefinida:
        // el mecanismo que protege del ensayo de contraseñas se convertiría en
        // una herramienta para negarle el servicio a su titular.
        if (activoA(ahora)) {
            return this;
        }
        int siguiente = intentosFallidos + 1;
        return siguiente >= umbral
                ? new Bloqueo(siguiente, ahora.plus(duracion))
                : new Bloqueo(siguiente, null);
    }

    /** Tras una autenticación exitosa el contador se reinicia (RF-USR-09). */
    public Bloqueo reiniciado() {
        return LIMPIO;
    }
}
