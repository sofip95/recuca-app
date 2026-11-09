package co.recuca.empleados.dominio;

import co.recuca.compartido.dominio.EmpleadoId;
import co.recuca.compartido.dominio.PeriodoLaboralId;
import co.recuca.compartido.dominio.ReglaDeNegocioViolada;

import java.time.Instant;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/**
 * Solicitud de actualización de datos del empleado (CU-011 a CU-014).
 *
 * <p>Trazabilidad: RF-EMP-04, RF-EMP-05 · RN-02 (sin solicitud, el empleado no
 * edita nada), RN-07, RN-11, RN-14, RN-19.</p>
 *
 * <h2>Qué es esta clase y qué no</h2>
 *
 * <p>Es <b>la llave</b>, no la edición. Una solicitud vigente no cambia ningún
 * dato: habilita al empleado sobre una lista concreta de campos y durante una
 * sola vez. El cambio lo hace CU-014, y al hacerlo consume la llave
 * ({@link #atender}). Separarlos es lo que hace que RN-02 sea una regla y no una
 * costumbre: sin una solicitud en este estado, no hay ninguna ruta por la que el
 * empleado pueda modificar su ficha.</p>
 *
 * <h2>El estado inicial depende de quién la creó, y no es un detalle</h2>
 *
 * <p>La del administrador nace {@link EstadoDeSolicitud#VIGENTE}: él es quien
 * autoriza, de modo que pedirse permiso a sí mismo sería un paso vacío (CU-011
 * paso 4). La del empleado nace {@link EstadoDeSolicitud#PENDIENTE_DE_APROBACION}
 * y <b>no habilita nada</b> hasta que alguien la apruebe: es el criterio de
 * aceptación 1 de CU-012, «crear la solicitud no habilita la edición». La base lo
 * respalda con {@code ck_solicitud_origen_estado}.</p>
 *
 * <h2>Una sola tabla para dos tipos de solicitud</h2>
 *
 * <p>{@code empleados.solicitud_habilitacion} guarda también las de carga de
 * documento, que son de M03 (DEC-037). Esta clase representa únicamente las de
 * tipo {@code ACTUALIZACION_DE_DATOS}: el tipo no es un atributo del agregado
 * sino el criterio por el que el adaptador filtra, porque un agregado que
 * pudiera «ser de otro tipo» tendría que decidir en cada operación si le
 * corresponde ejecutarla.</p>
 *
 * <h2>Nada se elimina (RN-19)</h2>
 *
 * <p>Atendida, rechazada o cancelada, la solicitud permanece y sigue consultable.
 * Ninguna operación de esta clase borra: las tres transiciones finales cambian el
 * estado y anotan el instante en que ocurrieron.</p>
 */
public final class SolicitudDeActualizacion {

    private static final int MAXIMO_TEXTO = 500;

    private final SolicitudId id;                    // nulo mientras no se ha persistido
    private final EmpleadoId empleadoId;
    private final PeriodoLaboralId periodoLaboralId;
    private final OrigenDeSolicitud origen;
    private final Set<String> campos;
    private final String observacion;                // del administrador, opcional (CU-011 paso 3)
    private final String motivoEmpleado;             // obligatorio si la inició el empleado
    private final Instant creadaEn;

    private EstadoDeSolicitud estado;
    private String motivoResolucion;
    private Instant resueltaEn;
    private Instant atendidaEn;

    private SolicitudDeActualizacion(SolicitudId id,
                                     EmpleadoId empleadoId,
                                     PeriodoLaboralId periodoLaboralId,
                                     OrigenDeSolicitud origen,
                                     EstadoDeSolicitud estado,
                                     Collection<String> campos,
                                     String observacion,
                                     String motivoEmpleado,
                                     String motivoResolucion,
                                     Instant creadaEn,
                                     Instant resueltaEn,
                                     Instant atendidaEn) {
        this.id = id;
        this.empleadoId = Objects.requireNonNull(empleadoId, "La solicitud necesita un empleado");
        this.periodoLaboralId = Objects.requireNonNull(periodoLaboralId,
                "La solicitud pertenece a un periodo laboral (criterio C7)");
        this.origen = Objects.requireNonNull(origen, "El origen es obligatorio");
        this.estado = Objects.requireNonNull(estado, "El estado es obligatorio");
        this.campos = normalizar(campos);
        this.observacion = Textos.opcional(observacion, "la observación", MAXIMO_TEXTO);
        this.motivoEmpleado = Textos.opcional(motivoEmpleado, "el motivo", MAXIMO_TEXTO);
        this.motivoResolucion = Textos.opcional(motivoResolucion, "el motivo de la resolución", MAXIMO_TEXTO);
        this.creadaEn = Objects.requireNonNull(creadaEn, "Falta el instante de creación");
        this.resueltaEn = resueltaEn;
        this.atendidaEn = atendidaEn;
    }

    /**
     * CU-011 · el administrador habilita al empleado sobre unos campos concretos.
     *
     * <p>Nace vigente: no hay nada que aprobar porque quien aprueba es quien la
     * creó. La observación es opcional (paso 3) y va dirigida al empleado.</p>
     */
    public static SolicitudDeActualizacion generadaPorElAdministrador(EmpleadoId empleadoId,
                                                                     PeriodoLaboralId periodoLaboralId,
                                                                     Collection<String> campos,
                                                                     String observacion,
                                                                     Instant ahora) {
        return new SolicitudDeActualizacion(null, empleadoId, periodoLaboralId,
                OrigenDeSolicitud.ADMINISTRADOR, EstadoDeSolicitud.VIGENTE,
                campos, observacion, null, null, ahora, null, null);
    }

    /**
     * CU-012 · el empleado pide autorización para corregir información suya.
     *
     * <p>El motivo es <b>obligatorio</b> —paso 3: «indica los campos, describe el
     * motivo y confirma»— y no por formalismo: es lo único que el administrador
     * tiene delante para decidir en CU-013, donde no hay más contexto que este
     * texto y la lista de campos.</p>
     */
    public static SolicitudDeActualizacion iniciadaPorElEmpleado(EmpleadoId empleadoId,
                                                                 PeriodoLaboralId periodoLaboralId,
                                                                 Collection<String> campos,
                                                                 String motivo,
                                                                 Instant ahora) {
        return new SolicitudDeActualizacion(null, empleadoId, periodoLaboralId,
                OrigenDeSolicitud.EMPLEADO, EstadoDeSolicitud.PENDIENTE_DE_APROBACION,
                campos, null,
                Textos.obligatorio(motivo, "el motivo de la solicitud", MAXIMO_TEXTO),
                null, ahora, null, null);
    }

    /** Reconstrucción desde la base. No valida transiciones: el estado ya ocurrió. */
    public static SolicitudDeActualizacion rehidratar(SolicitudId id,
                                                      EmpleadoId empleadoId,
                                                      PeriodoLaboralId periodoLaboralId,
                                                      OrigenDeSolicitud origen,
                                                      EstadoDeSolicitud estado,
                                                      Collection<String> campos,
                                                      String observacion,
                                                      String motivoEmpleado,
                                                      String motivoResolucion,
                                                      Instant creadaEn,
                                                      Instant resueltaEn,
                                                      Instant atendidaEn) {
        return new SolicitudDeActualizacion(
                Objects.requireNonNull(id, "Una solicitud rehidratada tiene identificador"),
                empleadoId, periodoLaboralId, origen, estado, campos, observacion,
                motivoEmpleado, motivoResolucion, creadaEn, resueltaEn, atendidaEn);
    }

    /**
     * CU-013 · el administrador aprueba, y con ello la solicitud empieza a
     * habilitar.
     */
    public void aprobar(Instant ahora) {
        exigirPendiente("aprobar");
        this.estado = EstadoDeSolicitud.VIGENTE;
        this.resueltaEn = Objects.requireNonNull(ahora, "Falta el instante de la resolución");
    }

    /**
     * CU-013 · el administrador rechaza, y el motivo se conserva.
     *
     * <p>Obligatorio por el criterio de aceptación 2: «el rechazo conserva su
     * motivo y queda consultable». Un rechazo sin motivo deja al empleado sin
     * saber qué corregir para volver a pedirlo, y convierte la decisión en algo
     * que no se puede revisar después.</p>
     */
    public void rechazar(String motivo, Instant ahora) {
        exigirPendiente("rechazar");
        this.motivoResolucion = Textos.obligatorio(motivo, "el motivo del rechazo", MAXIMO_TEXTO);
        this.estado = EstadoDeSolicitud.RECHAZADA;
        this.resueltaEn = Objects.requireNonNull(ahora, "Falta el instante de la resolución");
    }

    /**
     * CU-014 paso 5 · el empleado ejecutó la actualización y la llave se consume.
     *
     * <p>«Atendida la solicitud, deja de habilitar nuevas ediciones» es su
     * criterio de aceptación 4. De ahí que sea un cambio de estado y no un
     * contador: la solicitud habilita <b>una</b> actualización, no un permiso
     * abierto sobre esos campos.</p>
     */
    public void atender(Instant ahora) {
        if (estado != EstadoDeSolicitud.VIGENTE) {
            throw new ReglaDeNegocioViolada("SOLICITUD_NO_VIGENTE",
                    "La solicitud no está vigente: está " + estado
                    + ", y no habilita ninguna edición (CU-014 FE-01, RN-02).");
        }
        this.estado = EstadoDeSolicitud.ATENDIDA;
        this.atendidaEn = Objects.requireNonNull(ahora, "Falta el instante en que se atendió");
    }

    /** Si esta solicitud habilita ese campo <b>ahora mismo</b>. */
    public boolean habilita(String codigoDeCampo) {
        return estado == EstadoDeSolicitud.VIGENTE && campos.contains(codigoDeCampo);
    }

    /**
     * Los códigos que la petición modificó y esta solicitud <b>no</b> habilita
     * (CU-014 FE-02).
     *
     * <p>Devuelve la lista en vez de lanzar porque quien la pide tiene algo que
     * hacer antes de fallar: registrar el intento. RN-02 no se cumple impidiendo
     * la pantalla —la petición puede construirse a mano— sino comprobando en el
     * servidor qué cambió de verdad y dejando constancia de quien lo intentó.</p>
     */
    public List<String> fueraDeAlcance(Collection<String> codigosModificados) {
        return codigosModificados.stream().filter(c -> !campos.contains(c)).sorted().toList();
    }

    /** Si comparte algún campo con otra solicitud (CU-011 FE-01, CU-012 FE-01). */
    public boolean seSolapaCon(Collection<String> otrosCampos) {
        return otrosCampos.stream().anyMatch(campos::contains);
    }

    private void exigirPendiente(String operacion) {
        if (estado != EstadoDeSolicitud.PENDIENTE_DE_APROBACION) {
            // CU-013 FE-01: si el empleado fue retirado mientras esperaba, la
            // solicitud figura como CANCELADA_POR_RETIRO y «no admite
            // resolución». El mensaje nombra el estado porque el administrador
            // necesita saber por qué no puede, no solo que no puede.
            throw new ReglaDeNegocioViolada("SOLICITUD_NO_PENDIENTE",
                    "No se puede " + operacion + " una solicitud en estado " + estado
                    + " (CU-013 FE-01).");
        }
    }

    /**
     * Los campos, sin repetidos y en el orden en que llegaron.
     *
     * <p>Vacía es un error y no una solicitud que no habilita nada: una solicitud
     * sin campos pasaría por todos los estados sin poder habilitar jamás una
     * edición, y el empleado la vería como una autorización que no funciona.</p>
     */
    private static Set<String> normalizar(Collection<String> campos) {
        Objects.requireNonNull(campos, "La solicitud necesita al menos un campo");
        Set<String> unicos = new LinkedHashSet<>();
        for (String c : campos) {
            unicos.add(Textos.obligatorio(c, "el código del campo", 60));
        }
        if (unicos.isEmpty()) {
            throw new ReglaDeNegocioViolada("SOLICITUD_SIN_CAMPOS",
                    "Una solicitud de actualización debe habilitar al menos un campo (CU-011 paso 3).");
        }
        // unmodifiableSet sobre LinkedHashSet y no Set.copyOf: el segundo no
        // conserva el orden, y el orden es el que el administrador eligió al
        // marcar los campos. Es lo que la pantalla del empleado presenta.
        return Collections.unmodifiableSet(unicos);
    }

    public Optional<SolicitudId> id()            { return Optional.ofNullable(id); }
    public EmpleadoId empleadoId()               { return empleadoId; }
    public PeriodoLaboralId periodoLaboralId()   { return periodoLaboralId; }
    public OrigenDeSolicitud origen()            { return origen; }
    public EstadoDeSolicitud estado()            { return estado; }
    public Set<String> campos()                  { return campos; }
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
        return "Solicitud[" + (id == null ? "nueva" : id) + " " + estado
                + " campos=" + campos.size() + "]";
    }
}
