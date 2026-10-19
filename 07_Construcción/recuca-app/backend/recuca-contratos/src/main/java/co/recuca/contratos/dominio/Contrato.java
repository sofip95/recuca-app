package co.recuca.contratos.dominio;

import co.recuca.compartido.dominio.ArchivoAlmacenado;
import co.recuca.compartido.dominio.EmpleadoId;
import co.recuca.compartido.dominio.PeriodoLaboralId;
import co.recuca.compartido.dominio.ReglaDeNegocioViolada;

import java.time.LocalDate;
import java.util.Objects;
import java.util.Optional;

/**
 * Un contrato laboral (CU-031, RN-03).
 *
 * <h2>Los contratos nunca se sobrescriben</h2>
 *
 * <p>Renovar ({@link #renovarComoNuevo}) no muta este contrato hacia el
 * futuro: pasa este a {@code TERMINADO_POR_RENOVACION} y devuelve un
 * agregado {@code Contrato} nuevo, enlazado por {@code contratoAnteriorId}.
 * El historial completo (CU-033) es, por construcción, la cadena de esos
 * enlaces — no hay una operación que lo reconstruya porque nunca se pierde
 * nada que reconstruir.</p>
 *
 * <h2>«Vencido» no se almacena (DEC-031)</h2>
 *
 * <p>{@link #estaVencido(LocalDate)} compara la fecha de terminación con una
 * fecha que recibe como parámetro, nunca con el reloj del sistema
 * directamente (regla de arquitectura): el dominio no llama a
 * {@code LocalDate.now()}. Solo un contrato {@code VIGENTE} puede estar
 * vencido — uno ya terminado simplemente está terminado, y CU-037 paso 5 es
 * explícito en que un contrato vencido conserva su estado vigente hasta que
 * se resuelva.</p>
 */
public final class Contrato {

    private static final int MAXIMO_AREA = 120;

    private final ContratoId id;                      // nulo mientras no se ha persistido
    private final EmpleadoId empleadoId;
    private final PeriodoLaboralId periodoLaboralId;
    private TipoContrato tipo;
    private CargoId cargoId;
    private String areaDependencia;
    private final LocalDate fechaInicio;
    private boolean tieneVencimiento;
    private LocalDate fechaTerminacion;
    private EstadoDelContrato estado;
    private MotivoTerminacion motivoTerminacion;
    private LocalDate fechaTerminacionEfectiva;
    private final ContratoId contratoAnteriorId;       // nulo salvo en una renovación
    private final ArchivoAlmacenado archivo;           // nulo si no se adjuntó el documento real

    private Contrato(ContratoId id, EmpleadoId empleadoId, PeriodoLaboralId periodoLaboralId, TipoContrato tipo,
                     CargoId cargoId, String areaDependencia, LocalDate fechaInicio, boolean tieneVencimiento,
                     LocalDate fechaTerminacion, EstadoDelContrato estado, MotivoTerminacion motivoTerminacion,
                     LocalDate fechaTerminacionEfectiva, ContratoId contratoAnteriorId, ArchivoAlmacenado archivo) {
        this.id = id;
        this.empleadoId = Objects.requireNonNull(empleadoId, "El contrato necesita un empleado");
        this.periodoLaboralId = Objects.requireNonNull(periodoLaboralId,
                "El contrato pertenece a un periodo laboral (criterio C7)");
        this.tipo = Objects.requireNonNull(tipo, "El tipo de contrato es obligatorio");
        this.cargoId = Objects.requireNonNull(cargoId, "El cargo es obligatorio (RF-CON-05)");
        this.areaDependencia = exigirArea(areaDependencia);
        this.fechaInicio = Objects.requireNonNull(fechaInicio, "La fecha de inicio es obligatoria");
        exigirCoherenciaDeTipo(tipo, tieneVencimiento);
        exigirCoherenciaDeFechas(fechaInicio, fechaTerminacion);
        this.tieneVencimiento = tieneVencimiento;
        this.fechaTerminacion = fechaTerminacion;
        this.estado = Objects.requireNonNull(estado, "El estado es obligatorio");
        this.motivoTerminacion = motivoTerminacion;
        this.fechaTerminacionEfectiva = fechaTerminacionEfectiva;
        this.contratoAnteriorId = contratoAnteriorId;
        this.archivo = archivo;
    }

    /**
     * CU-031 pasos 2 a 6 · contrato nuevo, en estado vigente.
     *
     * @param archivo el documento real del contrato, si el administrador lo adjuntó; {@code null}
     *        si todavía no se tiene a mano (no bloquea el registro).
     */
    public static Contrato nuevo(EmpleadoId empleadoId, PeriodoLaboralId periodoLaboralId, TipoContrato tipo,
                                 CargoId cargoId, String areaDependencia, LocalDate fechaInicio,
                                 LocalDate fechaTerminacion, ArchivoAlmacenado archivo) {
        return new Contrato(null, empleadoId, periodoLaboralId, tipo, cargoId, areaDependencia, fechaInicio,
                fechaTerminacion != null, fechaTerminacion, EstadoDelContrato.VIGENTE, null, null, null, archivo);
    }

    /**
     * Reconstrucción desde la base. No revalida, mismo razonamiento que
     * {@code TipoDocumento.rehidratar} (DEC-157): la coherencia que
     * comprueba el constructor la garantizan también los CHECK de la base
     * ({@code ck_contrato_indefinido}, {@code ck_contrato_fijo}, {@code
     * ck_contrato_fechas}), de modo que ninguna fila real puede incumplirla.
     */
    public static Contrato rehidratar(ContratoId id, EmpleadoId empleadoId, PeriodoLaboralId periodoLaboralId,
                                      TipoContrato tipo, CargoId cargoId, String areaDependencia,
                                      LocalDate fechaInicio, boolean tieneVencimiento, LocalDate fechaTerminacion,
                                      EstadoDelContrato estado, MotivoTerminacion motivoTerminacion,
                                      LocalDate fechaTerminacionEfectiva, ContratoId contratoAnteriorId,
                                      ArchivoAlmacenado archivo) {
        return new Contrato(Objects.requireNonNull(id, "Un contrato rehidratado tiene identificador"),
                empleadoId, periodoLaboralId, tipo, cargoId, areaDependencia, fechaInicio, tieneVencimiento,
                fechaTerminacion, estado, motivoTerminacion, fechaTerminacionEfectiva, contratoAnteriorId, archivo);
    }

    /**
     * CU-032 · construye el contrato renovado (el nuevo registro), y dentro
     * del mismo paso termina EL RECEPTOR ({@code this}, el contrato
     * anterior) por renovación. Ninguno de los dos se guarda aquí: eso es
     * responsabilidad del repositorio, en la misma transacción del caso de
     * uso.
     *
     * @param fechaTerminacionAnterior lo que se toma como fecha efectiva de
     *        terminación del contrato anterior: el día en que empieza la
     *        continuidad del nuevo (no necesariamente su fecha de
     *        terminación pactada, que puede no existir si era indefinido).
     * @param archivoNuevo el documento real del contrato renovado, si se adjuntó; el
     *        contrato anterior conserva el suyo propio sin cambios.
     */
    public Contrato renovarComoNuevo(TipoContrato tipoNuevo, CargoId cargoNuevoId, String areaNueva,
                                     LocalDate fechaInicioNueva, LocalDate fechaTerminacionNueva,
                                     LocalDate fechaTerminacionAnterior, ArchivoAlmacenado archivoNuevo) {
        if (estado != EstadoDelContrato.VIGENTE) {
            throw new ReglaDeNegocioViolada("SIN_CONTRATO_VIGENTE",
                    "Solo se renueva un contrato vigente (CU-032 FE-01).");
        }
        if (fechaTerminacion != null && fechaInicioNueva.isBefore(fechaTerminacion)) {
            throw new ReglaDeNegocioViolada("FECHAS_TRASLAPADAS",
                    "La fecha de inicio del contrato nuevo no puede ser anterior a la terminación del anterior "
                    + "(CU-032 FE-02).");
        }

        this.estado = EstadoDelContrato.TERMINADO_POR_RENOVACION;
        this.motivoTerminacion = MotivoTerminacion.RENOVACION;
        this.fechaTerminacionEfectiva = fechaTerminacionAnterior;

        Contrato nuevo = new Contrato(null, empleadoId, periodoLaboralId, tipoNuevo, cargoNuevoId, areaNueva,
                fechaInicioNueva, fechaTerminacionNueva != null, fechaTerminacionNueva, EstadoDelContrato.VIGENTE,
                null, null, this.id, archivoNuevo);
        return nuevo;
    }

    /** CU-038 · registrar la terminación de un contrato vigente, sin que nazca otro. */
    public void terminar(LocalDate fechaEfectiva, MotivoTerminacion motivo) {
        if (estado != EstadoDelContrato.VIGENTE) {
            throw new ReglaDeNegocioViolada("SIN_CONTRATO_VIGENTE",
                    "No hay contrato vigente que terminar (CU-038 FE-01).");
        }
        Objects.requireNonNull(motivo, "El motivo de terminación es obligatorio (CU-038 paso 2)");
        if (motivo == MotivoTerminacion.RENOVACION || motivo == MotivoTerminacion.RETIRO_DEL_EMPLEADO) {
            throw new ReglaDeNegocioViolada("MOTIVO_NO_DISPONIBLE",
                    "Ese motivo lo asigna el propio sistema, no se registra a mano (CU-038 paso 2).");
        }
        if (fechaEfectiva.isBefore(fechaInicio)) {
            throw new ReglaDeNegocioViolada("FECHA_ANTERIOR_AL_INICIO",
                    "La fecha de terminación no puede ser anterior a la de inicio del contrato (CU-038 FE-02).");
        }
        this.estado = EstadoDelContrato.TERMINADO;
        this.motivoTerminacion = motivo;
        this.fechaTerminacionEfectiva = fechaEfectiva;
    }

    /**
     * Devuelve este mismo contrato con el archivo ya guardado asignado. Se usa para cerrar la
     * ventana de archivo huérfano (hallazgo de revisión, DEC-189): el archivo solo se guarda en
     * {@code AlmacenDeArchivos} después de que {@link #nuevo} o {@link #renovarComoNuevo} validaron
     * el contrato, justo antes de persistirlo.
     */
    public Contrato conArchivo(ArchivoAlmacenado archivo) {
        return new Contrato(id, empleadoId, periodoLaboralId, tipo, cargoId, areaDependencia, fechaInicio,
                tieneVencimiento, fechaTerminacion, estado, motivoTerminacion, fechaTerminacionEfectiva,
                contratoAnteriorId, archivo);
    }

    /** DEC-031 · solo un contrato vigente puede mostrarse como vencido; uno terminado ya está resuelto. */
    public boolean estaVencido(LocalDate hoy) {
        return estado == EstadoDelContrato.VIGENTE && tieneVencimiento && fechaTerminacion != null
                && fechaTerminacion.isBefore(hoy);
    }

    private static String exigirArea(String valor) {
        if (valor == null || valor.isBlank()) {
            throw new IllegalArgumentException("El área o dependencia es obligatoria (RF-CON-05, se deriva del cargo)");
        }
        String recortada = valor.strip();
        if (recortada.length() > MAXIMO_AREA) {
            throw new IllegalArgumentException("El área o dependencia no puede superar " + MAXIMO_AREA + " caracteres");
        }
        return recortada;
    }

    private static void exigirCoherenciaDeTipo(TipoContrato tipo, boolean tieneVencimiento) {
        if (tipo.esIndefinido() && tieneVencimiento) {
            throw new ReglaDeNegocioViolada("INDEFINIDO_CON_VENCIMIENTO",
                    "Un contrato a término indefinido no lleva fecha de terminación (CU-031 FA-01).");
        }
        if (!tipo.esIndefinido() && !tieneVencimiento) {
            throw new ReglaDeNegocioViolada("VENCIMIENTO_EXIGIDO",
                    "Este tipo de contrato exige fecha de terminación: sin ella no podría alertar su "
                    + "vencimiento (CU-031 FE-04).");
        }
    }

    private static void exigirCoherenciaDeFechas(LocalDate fechaInicio, LocalDate fechaTerminacion) {
        if (fechaTerminacion != null && fechaTerminacion.isBefore(fechaInicio)) {
            throw new ReglaDeNegocioViolada("FECHA_TERMINACION_ANTERIOR_AL_INICIO",
                    "La fecha de terminación no puede ser anterior a la de inicio (CU-031 FE-02).");
        }
    }

    public Optional<ContratoId> id()                        { return Optional.ofNullable(id); }
    public EmpleadoId empleadoId()                          { return empleadoId; }
    public PeriodoLaboralId periodoLaboralId()              { return periodoLaboralId; }
    public TipoContrato tipo()                              { return tipo; }
    public CargoId cargoId()                                { return cargoId; }
    public String areaDependencia()                         { return areaDependencia; }
    public LocalDate fechaInicio()                          { return fechaInicio; }
    public boolean tieneVencimiento()                       { return tieneVencimiento; }
    public Optional<LocalDate> fechaTerminacion()           { return Optional.ofNullable(fechaTerminacion); }
    public EstadoDelContrato estado()                       { return estado; }
    public Optional<MotivoTerminacion> motivoTerminacion()  { return Optional.ofNullable(motivoTerminacion); }
    public Optional<LocalDate> fechaTerminacionEfectiva()   { return Optional.ofNullable(fechaTerminacionEfectiva); }
    public Optional<ContratoId> contratoAnteriorId()        { return Optional.ofNullable(contratoAnteriorId); }
    public Optional<ArchivoAlmacenado> archivo()            { return Optional.ofNullable(archivo); }
    public boolean estaVigente()                            { return estado == EstadoDelContrato.VIGENTE; }

    @Override
    public String toString() {
        return "Contrato[" + (id == null ? "nuevo" : id) + " empleado=" + empleadoId + " " + tipo + " " + estado + "]";
    }
}
