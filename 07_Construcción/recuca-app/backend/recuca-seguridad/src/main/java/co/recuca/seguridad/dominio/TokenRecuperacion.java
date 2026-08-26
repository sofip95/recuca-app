package co.recuca.seguridad.dominio;

import co.recuca.compartido.dominio.CuentaAccesoId;

import java.time.Duration;
import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

/**
 * Enlace de recuperación de contraseña: un solo uso y vigencia limitada
 * (RF-USR-06, CU-128).
 *
 * <p>Igual que la sesión, guarda la <b>huella</b> del token y no el token. El
 * criterio de aceptación 6 de CU-128 lo exige literalmente.</p>
 */
public class TokenRecuperacion {

    /** CU-128 paso 4: treinta minutos. */
    public static final Duration VIGENCIA = Duration.ofMinutes(30);

    private final Long id;
    private final CuentaAccesoId cuentaAccesoId;
    private final String tokenHash;
    private final Instant emitidoEn;
    private final Instant expiraEn;
    private boolean usado;

    private TokenRecuperacion(Long id, CuentaAccesoId cuentaAccesoId, String tokenHash,
                              Instant emitidoEn, Instant expiraEn, boolean usado) {
        this.id = id;
        this.cuentaAccesoId = Objects.requireNonNull(cuentaAccesoId);
        this.tokenHash = Objects.requireNonNull(tokenHash);
        this.emitidoEn = Objects.requireNonNull(emitidoEn);
        this.expiraEn = Objects.requireNonNull(expiraEn);
        this.usado = usado;
    }

    public static TokenRecuperacion emitir(CuentaAccesoId cuentaAccesoId, String tokenHash, Instant ahora) {
        return new TokenRecuperacion(null, cuentaAccesoId, tokenHash, ahora, ahora.plus(VIGENCIA), false);
    }

    public static TokenRecuperacion rehidratar(Long id, CuentaAccesoId cuentaAccesoId, String tokenHash,
                                               Instant emitidoEn, Instant expiraEn, boolean usado) {
        return new TokenRecuperacion(Objects.requireNonNull(id), cuentaAccesoId, tokenHash,
                emitidoEn, expiraEn, usado);
    }

    /**
     * Un token sirve si no se usó y no ha vencido.
     *
     * <p>CU-128 FE-01 obliga a que las tres causas de rechazo —inexistente, ya
     * usado y vencido— produzcan el mismo mensaje. Por eso esta consulta
     * devuelve un booleano y no un motivo: quien la llama no puede distinguirlas
     * ni siquiera por descuido.</p>
     */
    public boolean utilizableA(Instant instante) {
        return !usado && instante.isBefore(expiraEn);
    }

    public void marcarUsado() {
        this.usado = true;
    }

    public Optional<Long> id()             { return Optional.ofNullable(id); }
    public CuentaAccesoId cuentaAccesoId() { return cuentaAccesoId; }
    public String tokenHash()              { return tokenHash; }
    public Instant emitidoEn()             { return emitidoEn; }
    public Instant expiraEn()              { return expiraEn; }
    public boolean usado()                 { return usado; }
}
