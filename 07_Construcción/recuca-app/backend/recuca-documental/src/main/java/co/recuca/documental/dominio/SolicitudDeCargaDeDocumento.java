package co.recuca.documental.dominio;

import co.recuca.compartido.dominio.EmpleadoId;
import co.recuca.compartido.dominio.PeriodoLaboralId;
import co.recuca.compartido.dominio.ReglaDeNegocioViolada;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

/**
 * Solicitud de carga de documento (CU-022 a CU-025).
 *
 * <p>Trazabilidad: RF-DOC-04 · RN-02 (sin solicitud, el empleado no carga
 * nada), RN-05, RN-07, RN-11, RN-14, RN-19.</p>
 *
 * <h2>La misma tabla que las solicitudes de actualización de M02, un agregado distinto</h2>
 *
 * <p>{@code empleados.solicitud_habilitacion} guarda también las de
 * actualización de datos de M02 (DEC-037: «una sola entidad parametrizada por
 * tipo»). Esta clase representa únicamente las de tipo {@code
 * CARGA_DE_DOCUMENTO}, exactamente como {@code
 * co.recuca.empleados.dominio.SolicitudDeActualizacion} representa solo las
 * de {@code ACTUALIZACION_DE_DATOS}: el tipo no es un atributo del agregado
 * sino el criterio por el que el adaptador filtra.</p>
 *
 * <h2>Es la llave, no la carga</h2>
 *
 * <p>Una solicitud vigente no carga ningún archivo: habilita al empleado sobre
 * un único tipo de documento y una sola vez. Cargar el archivo es CU-023, que
 * al hacerlo consume la llave ({@link #atender}).</p>
 *
 * <h2>«Otro»: sin tipo del catálogo (CU-022/CU-024, V23)</h2>
 *
 * <p>{@link #tipoDocumentoId()} es opcional: nulo cuando la solicitud pide
 * «Otro», con solo un {@link #nombreDocumento()} libre y sin ninguno de los
 * tipos de {@code documental.tipo_documento} — mismo criterio que {@code
 * DocumentoEmpleado} para la carga directa (CU-021 FA-04). Exactamente uno de
 * los dos está presente, nunca ambos ni ninguno: lo exige {@code
 * ck_solicitud_documento_exclusivo} en la base y lo repite aquí el
 * constructor para que ninguna instancia en memoria pueda incumplirlo.</p>
 */
public final class SolicitudDeCargaDeDocumento {

    private static final int MAXIMO_TEXTO = 500;
    private static final int MAXIMO_NOMBRE = 255;

    private final SolicitudDeCargaId id;              // nulo mientras no se ha persistido
    private final EmpleadoId empleadoId;
    private final PeriodoLaboralId periodoLaboralId;
    private final TipoDocumentoId tipoDocumentoId;     // nulo si es «Otro» (V23)
    private final String nombreDocumento;              // nulo salvo que sea «Otro» (V23)
    private final OrigenDeSolicitud origen;
    private final String observacion;                 // del administrador, opcional (CU-022 paso 3)
    private final String motivoEmpleado;               // obligatorio si la inició el empleado (CU-024 paso 3)
    private final Instant creadaEn;

    private EstadoDeSolicitud estado;
    private String motivoResolucion;
    private Instant resueltaEn;
    private Instant atendidaEn;

    private SolicitudDeCargaDeDocumento(SolicitudDeCargaId id, EmpleadoId empleadoId,
                                        PeriodoLaboralId periodoLaboralId, TipoDocumentoId tipoDocumentoId,
                                        String nombreDocumento, OrigenDeSolicitud origen, EstadoDeSolicitud estado,
                                        String observacion, String motivoEmpleado, String motivoResolucion,
                                        Instant creadaEn, Instant resueltaEn, Instant atendidaEn) {
        this.id = id;
        this.empleadoId = Objects.requireNonNull(empleadoId, "La solicitud necesita un empleado");
        this.periodoLaboralId = Objects.requireNonNull(periodoLaboralId,
                "La solicitud pertenece a un periodo laboral (criterio C7)");
        this.tipoDocumentoId = tipoDocumentoId;
        this.nombreDocumento = Textos.opcional(nombreDocumento, "el nombre del documento", MAXIMO_NOMBRE);
        exigirExactamenteUnTipo(tipoDocumentoId, this.nombreDocumento);
        this.origen = Objects.requireNonNull(origen, "El origen es obligatorio");
        this.estado = Objects.requireNonNull(estado, "El estado es obligatorio");
        this.observacion = Textos.opcional(observacion, "la observación", MAXIMO_TEXTO);
        this.motivoEmpleado = Textos.opcional(motivoEmpleado, "el motivo", MAXIMO_TEXTO);
        this.motivoResolucion = Textos.opcional(motivoResolucion, "el motivo de la resolución", MAXIMO_TEXTO);
        this.creadaEn = Objects.requireNonNull(creadaEn, "Falta el instante de creación");
        this.resueltaEn = resueltaEn;
        this.atendidaEn = atendidaEn;
    }

    private static void exigirExactamenteUnTipo(TipoDocumentoId tipoDocumentoId, String nombreDocumento) {
        boolean tieneTipo = tipoDocumentoId != null;
        boolean tieneNombre = nombreDocumento != null;
        if (tieneTipo == tieneNombre) {
            throw new ReglaDeNegocioViolada("TIPO_DE_DOCUMENTO_INCOHERENTE",
                    "La solicitud debe tener exactamente uno: un tipo del catálogo, o un nombre libre de «Otro» "
                    + "(CU-022/CU-024, V23).");
        }
    }

    /** CU-022 · el administrador habilita al empleado sobre un tipo de documento concreto. */
    public static SolicitudDeCargaDeDocumento generadaPorElAdministrador(EmpleadoId empleadoId,
                                                                         PeriodoLaboralId periodoLaboralId,
                                                                         TipoDocumentoId tipoDocumentoId,
                                                                         String observacion, Instant ahora) {
        return new SolicitudDeCargaDeDocumento(null, empleadoId, periodoLaboralId, tipoDocumentoId, null,
                OrigenDeSolicitud.ADMINISTRADOR, EstadoDeSolicitud.VIGENTE, observacion, null, null, ahora, null, null);
    }

    /** CU-022 FA-04 · igual, pero pidiendo «Otro» con un nombre libre en vez de un tipo del catálogo. */
    public static SolicitudDeCargaDeDocumento generadaPorElAdministradorOtro(EmpleadoId empleadoId,
                                                                              PeriodoLaboralId periodoLaboralId,
                                                                              String nombreDocumento,
                                                                              String observacion, Instant ahora) {
        return new SolicitudDeCargaDeDocumento(null, empleadoId, periodoLaboralId, null, nombreDocumento,
                OrigenDeSolicitud.ADMINISTRADOR, EstadoDeSolicitud.VIGENTE, observacion, null, null, ahora, null, null);
    }

    /**
     * CU-024 · el empleado pide autorización para cargar un documento suyo.
     *
     * <p>El motivo es obligatorio (paso 3): es lo único que el administrador
     * tiene delante para decidir en CU-025.</p>
     */
    public static SolicitudDeCargaDeDocumento iniciadaPorElEmpleado(EmpleadoId empleadoId,
                                                                    PeriodoLaboralId periodoLaboralId,
                                                                    TipoDocumentoId tipoDocumentoId,
                                                                    String motivo, Instant ahora) {
        return new SolicitudDeCargaDeDocumento(null, empleadoId, periodoLaboralId, tipoDocumentoId, null,
                OrigenDeSolicitud.EMPLEADO, EstadoDeSolicitud.PENDIENTE_DE_APROBACION, null,
                Textos.obligatorio(motivo, "el motivo de la solicitud", MAXIMO_TEXTO), null, ahora, null, null);
    }

    /** CU-024 FA-04 · igual, pero pidiendo «Otro» con un nombre libre en vez de un tipo del catálogo. */
    public static SolicitudDeCargaDeDocumento iniciadaPorElEmpleadoOtro(EmpleadoId empleadoId,
                                                                        PeriodoLaboralId periodoLaboralId,
                                                                        String nombreDocumento, String motivo,
                                                                        Instant ahora) {
        return new SolicitudDeCargaDeDocumento(null, empleadoId, periodoLaboralId, null, nombreDocumento,
                OrigenDeSolicitud.EMPLEADO, EstadoDeSolicitud.PENDIENTE_DE_APROBACION, null,
                Textos.obligatorio(motivo, "el motivo de la solicitud", MAXIMO_TEXTO), null, ahora, null, null);
    }

    /** Reconstrucción desde la base. No revalida: ver el razonamiento en {@code TipoDocumento.rehidratar}. */
    public static SolicitudDeCargaDeDocumento rehidratar(SolicitudDeCargaId id, EmpleadoId empleadoId,
                                                         PeriodoLaboralId periodoLaboralId,
                                                         TipoDocumentoId tipoDocumentoId, String nombreDocumento,
                                                         OrigenDeSolicitud origen, EstadoDeSolicitud estado,
                                                         String observacion, String motivoEmpleado,
                                                         String motivoResolucion, Instant creadaEn,
                                                         Instant resueltaEn, Instant atendidaEn) {
        return new SolicitudDeCargaDeDocumento(
                Objects.requireNonNull(id, "Una solicitud rehidratada tiene identificador"),
                empleadoId, periodoLaboralId, tipoDocumentoId, nombreDocumento, origen, estado, observacion,
                motivoEmpleado, motivoResolucion, creadaEn, resueltaEn, atendidaEn);
    }

    /** CU-025 · el administrador aprueba, y con ello la solicitud empieza a habilitar. */
    public void aprobar(Instant ahora) {
        exigirPendiente("aprobar");
        this.estado = EstadoDeSolicitud.VIGENTE;
        this.resueltaEn = Objects.requireNonNull(ahora, "Falta el instante de la resolución");
    }

    /** CU-025 · el administrador rechaza, y el motivo se conserva. */
    public void rechazar(String motivo, Instant ahora) {
        exigirPendiente("rechazar");
        this.motivoResolucion = Textos.obligatorio(motivo, "el motivo del rechazo", MAXIMO_TEXTO);
        this.estado = EstadoDeSolicitud.RECHAZADA;
        this.resueltaEn = Objects.requireNonNull(ahora, "Falta el instante de la resolución");
    }

    /** CU-023 paso 6 · el empleado cargó el documento y la llave se consume. */
    public void atender(Instant ahora) {
        if (estado != EstadoDeSolicitud.VIGENTE) {
            throw new ReglaDeNegocioViolada("SOLICITUD_NO_VIGENTE",
                    "La solicitud no está vigente: está " + estado
                    + ", y no habilita ninguna carga (CU-023 FE-01, RN-02).");
        }
        this.estado = EstadoDeSolicitud.ATENDIDA;
        this.atendidaEn = Objects.requireNonNull(ahora, "Falta el instante en que se atendió");
    }

    private void exigirPendiente(String operacion) {
        if (estado != EstadoDeSolicitud.PENDIENTE_DE_APROBACION) {
            // CU-025 FE-01: si el empleado fue retirado mientras esperaba, la
            // solicitud figura como CANCELADA_POR_RETIRO y «no admite resolución».
            throw new ReglaDeNegocioViolada("SOLICITUD_NO_PENDIENTE",
                    "No se puede " + operacion + " una solicitud en estado " + estado + " (CU-025 FE-01).");
        }
    }

    public Optional<SolicitudDeCargaId> id()     { return Optional.ofNullable(id); }
    public EmpleadoId empleadoId()               { return empleadoId; }
    public PeriodoLaboralId periodoLaboralId()   { return periodoLaboralId; }
    public Optional<TipoDocumentoId> tipoDocumentoId() { return Optional.ofNullable(tipoDocumentoId); }
    public Optional<String> nombreDocumento()    { return Optional.ofNullable(nombreDocumento); }
    public OrigenDeSolicitud origen()            { return origen; }
    public EstadoDeSolicitud estado()            { return estado; }
    public boolean estaVigente()                 { return estado == EstadoDeSolicitud.VIGENTE; }
    public boolean estaEnCurso()                 { return estado.estaEnCurso(); }

    public Optional<String> observacion()        { return Optional.ofNullable(observacion); }
    public Optional<String> motivoEmpleado()     { return Optional.ofNullable(motivoEmpleado); }
    public Optional<String> motivoResolucion()   { return Optional.ofNullable(motivoResolucion); }
    public Instant creadaEn()                    { return creadaEn; }
    public Optional<Instant> resueltaEn()        { return Optional.ofNullable(resueltaEn); }
    public Optional<Instant> atendidaEn()        { return Optional.ofNullable(atendidaEn); }

    /**
     * Desde cuándo está vigente, para "cuánto lleva sin atender" (alerta de
     * solicitud atrasada). La del administrador nace vigente ({@code
     * creadaEn}); la del empleado solo queda vigente al aprobarse ({@code
     * resueltaEn}) — antes estaba pendiente de aprobación, no en manos del
     * empleado todavía.
     */
    public Instant vigenteDesde()                 { return resueltaEn != null ? resueltaEn : creadaEn; }

    @Override
    public String toString() {
        return "SolicitudDeCargaDeDocumento[" + (id == null ? "nueva" : id) + " " + estado
                + " tipo=" + tipoDocumentoId + "]";
    }
}
