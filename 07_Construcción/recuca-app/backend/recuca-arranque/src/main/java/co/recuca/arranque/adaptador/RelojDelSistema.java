package co.recuca.arranque.adaptador;

import co.recuca.compartido.dominio.Reloj;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;

/** Adaptador del puerto {@link Reloj}. Colombia opera todo el año en UTC-5. */
@Component
public class RelojDelSistema implements Reloj {

    private static final ZoneId BOGOTA = ZoneId.of("America/Bogota");

    private final Clock clock;

    public RelojDelSistema() {
        this(Clock.system(BOGOTA));
    }

    public RelojDelSistema(Clock clock) {
        this.clock = clock;
    }

    @Override
    public Instant ahora() {
        return clock.instant();
    }

    @Override
    public ZoneId zona() {
        return BOGOTA;
    }
}
