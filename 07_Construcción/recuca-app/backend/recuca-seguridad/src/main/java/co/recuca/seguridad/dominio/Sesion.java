package co.recuca.seguridad.dominio;

import co.recuca.compartido.dominio.CuentaAccesoId;
import co.recuca.compartido.dominio.SesionId;

import java.time.Duration;
import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

/**
 * Sesión ACTIVA de una cuenta (MER §5.2).
 *
 * <p>La tabla solo guarda las sesiones abiertas: al cerrarse, la fila se elimina
 * y el hecho queda como asiento en la bitácora, que ya lo registra por RN-07.
 * Es la tercera excepción documentada al criterio de no borrado (DEC-055), y por
 * el mismo motivo que las otras dos: material operativo, no información de
 * negocio. Conservar cada sesión cerrada duplicaría la bitácora en una tabla que
 * crece con cada inicio de sesión y que nadie consulta.</p>
 */
public class Sesion {

    /** RF-USR-10: cierre automático por inactividad. */
    public static final Duration INACTIVIDAD_MAXIMA = Duration.ofMinutes(30);

    private final SesionId id;
    private final CuentaAccesoId cuentaAccesoId;
    private final String tokenHash;
    private final TipoSesion tipo;
    private final Instant iniciadaEn;
    private Instant ultimaActividadEn;
    private Instant expiraEn;
    private final String direccionOrigen;

    private Sesion(SesionId id, CuentaAccesoId cuentaAccesoId, String tokenHash, TipoSesion tipo,
                   Instant iniciadaEn, Instant ultimaActividadEn, Instant expiraEn, String direccionOrigen) {
        this.id = id;
        this.cuentaAccesoId = Objects.requireNonNull(cuentaAccesoId);
        this.tokenHash = Objects.requireNonNull(tokenHash);
        this.tipo = Objects.requireNonNull(tipo);
        this.iniciadaEn = Objects.requireNonNull(iniciadaEn);
        this.ultimaActividadEn = Objects.requireNonNull(ultimaActividadEn);
        this.expiraEn = Objects.requireNonNull(expiraEn);
        this.direccionOrigen = direccionOrigen;
    }

    public static Sesion abrir(CuentaAccesoId cuentaAccesoId, String tokenHash, TipoSesion tipo,
                               Instant ahora, String direccionOrigen) {
        return new Sesion(null, cuentaAccesoId, tokenHash, tipo, ahora, ahora,
                ahora.plus(INACTIVIDAD_MAXIMA), direccionOrigen);
    }

    public static Sesion rehidratar(SesionId id, CuentaAccesoId cuentaAccesoId, String tokenHash,
                                    TipoSesion tipo, Instant iniciadaEn, Instant ultimaActividadEn,
                                    Instant expiraEn, String direccionOrigen) {
        return new Sesion(Objects.requireNonNull(id), cuentaAccesoId, tokenHash, tipo,
                iniciadaEn, ultimaActividadEn, expiraEn, direccionOrigen);
    }

    public boolean expiradaA(Instant instante) {
        return !instante.isBefore(expiraEn);
    }

    /**
     * Prolonga la sesión con cada petición atendida. La ventana es DESLIZANTE,
     * no absoluta: RF-USR-10 habla de inactividad, de modo que quien trabaja sin
     * pausa no debe verse expulsado a mitad de un formulario largo —y el Anexo D
     * tiene más de cuarenta campos, así que ese formulario existe—.
     */
    public void refrescar(Instant ahora) {
        this.ultimaActividadEn = ahora;
        this.expiraEn = ahora.plus(INACTIVIDAD_MAXIMA);
    }

    /** RN-20: la sesión restringida solo admite el cambio de contraseña. */
    public boolean esRestringida() {
        return tipo == TipoSesion.RESTRINGIDA;
    }

    public Optional<SesionId> id()      { return Optional.ofNullable(id); }
    public CuentaAccesoId cuentaAccesoId() { return cuentaAccesoId; }
    public String tokenHash()           { return tokenHash; }
    public TipoSesion tipo()            { return tipo; }
    public Instant iniciadaEn()         { return iniciadaEn; }
    public Instant ultimaActividadEn()  { return ultimaActividadEn; }
    public Instant expiraEn()           { return expiraEn; }
    public String direccionOrigen()     { return direccionOrigen; }
}
