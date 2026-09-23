package co.recuca.notificaciones.dominio;

import co.recuca.compartido.dominio.CuentaAccesoId;
import co.recuca.compartido.dominio.ReglaDeNegocioViolada;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

/**
 * Una notificación en la bandeja de un destinatario (CU-119, CU-120).
 *
 * <h2>Una fila por destinatario (FA-02)</h2>
 *
 * <p>Un evento con varios destinatarios —una capacitación dirigida a un
 * grupo, por ejemplo— genera una instancia de {@code Notificacion} por cada
 * uno, para que cada quien conserve su propio estado de lectura. Esta clase
 * no conoce el concepto de «evento con varios destinatarios»: esa
 * responsabilidad es del caso de uso ({@code GenerarNotificacionPorEvento}),
 * que crea tantas instancias como destinatarios reciba.</p>
 *
 * <h2>Nunca se elimina (RN-19)</h2>
 *
 * <p>No hay un método que borre ni un estado que oculte: {@link
 * #marcarComoLeida()} es la única transición del ciclo de vida.</p>
 */
public final class Notificacion {

    private static final int MAXIMO_TITULO = 200;
    private static final int MAXIMO_DESCRIPCION = 1000;
    private static final int MAXIMO_ORIGEN_ENTIDAD_TIPO = 60;

    private final NotificacionId id;                 // nulo mientras no se ha persistido
    private final CuentaAccesoId destinatarioCuentaId;
    private final TipoDeNotificacion tipo;
    private final String titulo;
    private final String descripcion;
    private final String origenEntidadTipo;
    private final Long origenEntidadId;
    private EstadoDeNotificacion estado;
    private final CanalDeNotificacion canal;
    private final Instant emitidaEn;
    private Instant leidaEn;

    private Notificacion(NotificacionId id, CuentaAccesoId destinatarioCuentaId, TipoDeNotificacion tipo,
                         String titulo, String descripcion, String origenEntidadTipo, Long origenEntidadId,
                         EstadoDeNotificacion estado, CanalDeNotificacion canal, Instant emitidaEn, Instant leidaEn) {
        this.id = id;
        this.destinatarioCuentaId = Objects.requireNonNull(destinatarioCuentaId,
                "Toda notificación tiene un destinatario (CU-119 paso 4)");
        this.tipo = Objects.requireNonNull(tipo, "El tipo de notificación es obligatorio");
        this.titulo = exigirTitulo(titulo);
        this.descripcion = recortarDescripcion(descripcion);
        this.origenEntidadTipo = exigirLongitud(origenEntidadTipo, MAXIMO_ORIGEN_ENTIDAD_TIPO,
                "El tipo de la entidad de origen");
        this.origenEntidadId = origenEntidadId;
        this.estado = Objects.requireNonNull(estado, "El estado es obligatorio");
        this.canal = Objects.requireNonNull(canal, "El canal es obligatorio");
        this.emitidaEn = Objects.requireNonNull(emitidaEn, "El instante de emisión es obligatorio");
        this.leidaEn = leidaEn;
    }

    /** CU-119 pasos 3 y 4 · una notificación nueva, siempre en estado no leída. */
    public static Notificacion nueva(CuentaAccesoId destinatarioCuentaId, TipoDeNotificacion tipo, String titulo,
                                     String descripcion, String origenEntidadTipo, Long origenEntidadId,
                                     CanalDeNotificacion canal, Instant emitidaEn) {
        return new Notificacion(null, destinatarioCuentaId, tipo, titulo, descripcion, origenEntidadTipo,
                origenEntidadId, EstadoDeNotificacion.NO_LEIDA, canal, emitidaEn, null);
    }

    /** Reconstrucción desde la base; no revalida (mismo criterio que {@code Contrato.rehidratar}, DEC-157). */
    public static Notificacion rehidratar(NotificacionId id, CuentaAccesoId destinatarioCuentaId,
                                          TipoDeNotificacion tipo, String titulo, String descripcion,
                                          String origenEntidadTipo, Long origenEntidadId,
                                          EstadoDeNotificacion estado, CanalDeNotificacion canal, Instant emitidaEn,
                                          Instant leidaEn) {
        return new Notificacion(Objects.requireNonNull(id, "Una notificación rehidratada tiene identificador"),
                destinatarioCuentaId, tipo, titulo, descripcion, origenEntidadTipo, origenEntidadId, estado, canal,
                emitidaEn, leidaEn);
    }

    /** CU-120 paso 4 y FA-02 · abrir la notificación, o marcarla junto con otras, la deja leída. */
    public void marcarComoLeida(Instant ahora) {
        if (estado == EstadoDeNotificacion.LEIDA) {
            return; // Idempotente: abrir dos veces la misma notificación no es un error.
        }
        this.estado = EstadoDeNotificacion.LEIDA;
        this.leidaEn = Objects.requireNonNull(ahora, "El instante de lectura es obligatorio");
    }

    private static String exigirTitulo(String valor) {
        if (valor == null || valor.isBlank()) {
            throw new ReglaDeNegocioViolada("TITULO_OBLIGATORIO", "El título de la notificación es obligatorio.");
        }
        String recortado = valor.strip();
        if (recortado.length() > MAXIMO_TITULO) {
            throw new ReglaDeNegocioViolada("TITULO_DEMASIADO_LARGO",
                    "El título no puede superar " + MAXIMO_TITULO + " caracteres.");
        }
        return recortado;
    }

    private static String recortarDescripcion(String valor) {
        if (valor == null) {
            return null;
        }
        String recortada = valor.strip();
        if (recortada.isEmpty()) {
            return null;
        }
        return recortada.length() > MAXIMO_DESCRIPCION ? recortada.substring(0, MAXIMO_DESCRIPCION) : recortada;
    }

    private static String exigirLongitud(String valor, int maximo, String etiqueta) {
        if (valor == null) {
            return null;
        }
        if (valor.length() > maximo) {
            throw new ReglaDeNegocioViolada("VALOR_DEMASIADO_LARGO", etiqueta + " no puede superar " + maximo
                    + " caracteres.");
        }
        return valor;
    }

    public Optional<NotificacionId> id()          { return Optional.ofNullable(id); }
    public CuentaAccesoId destinatarioCuentaId()   { return destinatarioCuentaId; }
    public TipoDeNotificacion tipo()               { return tipo; }
    public String titulo()                         { return titulo; }
    public Optional<String> descripcion()          { return Optional.ofNullable(descripcion); }
    public Optional<String> origenEntidadTipo()    { return Optional.ofNullable(origenEntidadTipo); }
    public Optional<Long> origenEntidadId()        { return Optional.ofNullable(origenEntidadId); }
    public EstadoDeNotificacion estado()           { return estado; }
    public CanalDeNotificacion canal()             { return canal; }
    public Instant emitidaEn()                     { return emitidaEn; }
    public Optional<Instant> leidaEn()             { return Optional.ofNullable(leidaEn); }
    public boolean estaLeida()                     { return estado == EstadoDeNotificacion.LEIDA; }

    @Override
    public String toString() {
        return "Notificacion[" + (id == null ? "nueva" : id) + " destinatario=" + destinatarioCuentaId + " "
                + tipo + " " + estado + "]";
    }
}
