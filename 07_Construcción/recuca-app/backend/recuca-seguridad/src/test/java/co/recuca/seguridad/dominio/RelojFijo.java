package co.recuca.seguridad.dominio;

import co.recuca.compartido.dominio.Reloj;

import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;

/**
 * Reloj controlado para las pruebas. Existe porque el dominio nunca llama a
 * {@code Instant.now()}: sin esto, probar la caducidad de la credencial inicial
 * a los treinta días exigiría esperar treinta días.
 */
public class RelojFijo implements Reloj {

    private Instant instante;

    public RelojFijo(Instant instante) {
        this.instante = instante;
    }

    public static RelojFijo en(String iso) {
        return new RelojFijo(Instant.parse(iso));
    }

    public void avanzar(Duration duracion) {
        this.instante = instante.plus(duracion);
    }

    @Override
    public Instant ahora() {
        return instante;
    }

    @Override
    public ZoneId zona() {
        return ZoneId.of("America/Bogota");
    }
}
