package co.recuca.contratos.dominio;

import co.recuca.compartido.dominio.ArchivoAlmacenado;
import co.recuca.compartido.dominio.EmpleadoId;
import co.recuca.compartido.dominio.EstadoDeFirma;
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
 *
 * <h2>Periodo de prueba (ampliación de CU-031/CU-032, V25)</h2>
 *
 * <p>A pedido directo de Sofía: opcional, igual que {@code tieneVencimiento}.
 * Lo que diligencia el administrador es una DURACIÓN —{@link
 * #duracionPeriodoDePrueba()} más {@link #unidadPeriodoDePrueba()}—, no una
 * fecha directa; {@link #fechaFinPeriodoDePrueba()} la deriva sumando esa
 * duración a {@link #fechaInicio()} (DEC-035: un mes no son 30 días, por eso
 * la unidad importa y no se normaliza todo a días).</p>
 *
 * <h2>Estado de la firma digital (CU-035, DEC-200)</h2>
 *
 * <p>El contrato se envía a firma desde M15 (modo «Contrato»). {@link
 * #estadoFirma()} es el reflejo de en qué va esa firma —nulo si nunca se
 * envió— y lo mantienen los suscriptores de los eventos de firma. {@link
 * #pendienteDeFirma()} es la columna {@code pendiente_de_firma} que V5 dejó
 * prevista para esto. Un rechazo no cambia el estado del contrato: sigue
 * vigente, marcado con el rechazo y su motivo.</p>
 */
public final class Contrato {

    private static final int MAXIMO_AREA = 120;
    private static final int MAXIMO_MOTIVO_FIRMA = 1000;
    static final String MESES = "MESES";
    static final String DIAS_CALENDARIO = "DIAS_CALENDARIO";

    private final ContratoId id;                      // nulo mientras no se ha persistido
    private final EmpleadoId empleadoId;
    private final PeriodoLaboralId periodoLaboralId;
    private TipoContrato tipo;
    private CargoId cargoId;
    private String areaDependencia;
    private final LocalDate fechaInicio;
    private boolean tieneVencimiento;
    private LocalDate fechaTerminacion;
    private boolean tienePeriodoDePrueba;
    private Integer duracionPeriodoDePrueba;
    private String unidadPeriodoDePrueba;
    private EstadoDelContrato estado;
    private MotivoTerminacion motivoTerminacion;
    private LocalDate fechaTerminacionEfectiva;
    private final ContratoId contratoAnteriorId;       // nulo salvo en una renovación
    private final ArchivoAlmacenado archivo;           // nulo si no se adjuntó el documento real
    private EstadoDeFirma estadoFirma;                 // nulo si nunca se envió a firma (DEC-200)
    private String motivoRechazoFirma;                 // solo cuando estadoFirma es RECHAZADO

    private Contrato(ContratoId id, EmpleadoId empleadoId, PeriodoLaboralId periodoLaboralId, TipoContrato tipo,
                     CargoId cargoId, String areaDependencia, LocalDate fechaInicio, boolean tieneVencimiento,
                     LocalDate fechaTerminacion, Integer duracionPeriodoDePrueba, String unidadPeriodoDePrueba,
                     EstadoDelContrato estado, MotivoTerminacion motivoTerminacion,
                     LocalDate fechaTerminacionEfectiva, ContratoId contratoAnteriorId, ArchivoAlmacenado archivo,
                     EstadoDeFirma estadoFirma, String motivoRechazoFirma) {
        this.id = id;
        this.empleadoId = Objects.requireNonNull(empleadoId, "El contrato necesita un empleado");
        this.periodoLaboralId = Objects.requireNonNull(periodoLaboralId,
                "El contrato pertenece a un periodo laboral");
        this.tipo = Objects.requireNonNull(tipo, "El tipo de contrato es obligatorio");
        this.cargoId = Objects.requireNonNull(cargoId, "El cargo es obligatorio");
        this.areaDependencia = exigirArea(areaDependencia);
        this.fechaInicio = Objects.requireNonNull(fechaInicio, "La fecha de inicio es obligatoria");
        exigirCoherenciaDeTipo(tipo, tieneVencimiento);
        exigirCoherenciaDeFechas(fechaInicio, fechaTerminacion);
        this.tieneVencimiento = tieneVencimiento;
        this.fechaTerminacion = fechaTerminacion;
        exigirCoherenciaDePeriodoDePrueba(duracionPeriodoDePrueba, unidadPeriodoDePrueba);
        this.tienePeriodoDePrueba = duracionPeriodoDePrueba != null;
        this.duracionPeriodoDePrueba = duracionPeriodoDePrueba;
        this.unidadPeriodoDePrueba = unidadPeriodoDePrueba;
        exigirPeriodoDePruebaDentroDelContrato(fechaInicio, fechaTerminacion, duracionPeriodoDePrueba,
                unidadPeriodoDePrueba);
        this.estado = Objects.requireNonNull(estado, "El estado es obligatorio");
        this.motivoTerminacion = motivoTerminacion;
        this.fechaTerminacionEfectiva = fechaTerminacionEfectiva;
        this.contratoAnteriorId = contratoAnteriorId;
        this.archivo = archivo;
        this.estadoFirma = estadoFirma;
        this.motivoRechazoFirma = motivoRechazoFirma;
    }

    /**
     * CU-031 pasos 2 a 6 · contrato nuevo, en estado vigente.
     *
     * @param archivo el documento real del contrato, si el administrador lo adjuntó; {@code null}
     *        si todavía no se tiene a mano (no bloquea el registro).
     * @param duracionPeriodoDePrueba cuánto dura el periodo de prueba, o {@code null} si este
     *        contrato no lleva uno (ampliación de CU-031, V25).
     * @param unidadPeriodoDePrueba {@code "DIAS_CALENDARIO"} o {@code "MESES"}; ignorado si
     *        {@code duracionPeriodoDePrueba} es nulo.
     */
    public static Contrato nuevo(EmpleadoId empleadoId, PeriodoLaboralId periodoLaboralId, TipoContrato tipo,
                                 CargoId cargoId, String areaDependencia, LocalDate fechaInicio,
                                 LocalDate fechaTerminacion, Integer duracionPeriodoDePrueba,
                                 String unidadPeriodoDePrueba, ArchivoAlmacenado archivo) {
        return new Contrato(null, empleadoId, periodoLaboralId, tipo, cargoId, areaDependencia, fechaInicio,
                fechaTerminacion != null, fechaTerminacion, duracionPeriodoDePrueba, unidadPeriodoDePrueba,
                EstadoDelContrato.VIGENTE, null, null, null, archivo, null, null);
    }

    /**
     * Reconstrucción desde la base. No revalida, mismo razonamiento que
     * {@code TipoDocumento.rehidratar} (DEC-157): la coherencia que
     * comprueba el constructor la garantizan también los CHECK de la base
     * ({@code ck_contrato_indefinido}, {@code ck_contrato_fijo}, {@code
     * ck_contrato_fechas}, {@code ck_contrato_periodo_prueba}), de modo que
     * ninguna fila real puede incumplirla.
     */
    public static Contrato rehidratar(ContratoId id, EmpleadoId empleadoId, PeriodoLaboralId periodoLaboralId,
                                      TipoContrato tipo, CargoId cargoId, String areaDependencia,
                                      LocalDate fechaInicio, boolean tieneVencimiento, LocalDate fechaTerminacion,
                                      Integer duracionPeriodoDePrueba, String unidadPeriodoDePrueba,
                                      EstadoDelContrato estado, MotivoTerminacion motivoTerminacion,
                                      LocalDate fechaTerminacionEfectiva, ContratoId contratoAnteriorId,
                                      ArchivoAlmacenado archivo, EstadoDeFirma estadoFirma,
                                      String motivoRechazoFirma) {
        return new Contrato(Objects.requireNonNull(id, "Un contrato rehidratado tiene identificador"),
                empleadoId, periodoLaboralId, tipo, cargoId, areaDependencia, fechaInicio, tieneVencimiento,
                fechaTerminacion, duracionPeriodoDePrueba, unidadPeriodoDePrueba, estado, motivoTerminacion,
                fechaTerminacionEfectiva, contratoAnteriorId, archivo, estadoFirma, motivoRechazoFirma);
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
     * @param duracionPeriodoDePruebaNueva el periodo de prueba del contrato nuevo, o {@code null}
     *        si no lleva uno — una renovación no hereda el del contrato anterior en automático: el
     *        administrador decide cada vez, igual que con el resto de los datos del contrato nuevo.
     */
    public Contrato renovarComoNuevo(TipoContrato tipoNuevo, CargoId cargoNuevoId, String areaNueva,
                                     LocalDate fechaInicioNueva, LocalDate fechaTerminacionNueva,
                                     Integer duracionPeriodoDePruebaNueva, String unidadPeriodoDePruebaNueva,
                                     LocalDate fechaTerminacionAnterior, ArchivoAlmacenado archivoNuevo) {
        if (estado != EstadoDelContrato.VIGENTE) {
            throw new ReglaDeNegocioViolada("SIN_CONTRATO_VIGENTE",
                    "Solo se renueva un contrato vigente.");
        }
        if (fechaTerminacion != null && fechaInicioNueva.isBefore(fechaTerminacion)) {
            throw new ReglaDeNegocioViolada("FECHAS_TRASLAPADAS",
                    "La fecha de inicio del contrato nuevo no puede ser anterior a la terminación del anterior"
                    + ".");
        }

        this.estado = EstadoDelContrato.TERMINADO_POR_RENOVACION;
        this.motivoTerminacion = MotivoTerminacion.RENOVACION;
        this.fechaTerminacionEfectiva = fechaTerminacionAnterior;

        Contrato nuevo = new Contrato(null, empleadoId, periodoLaboralId, tipoNuevo, cargoNuevoId, areaNueva,
                fechaInicioNueva, fechaTerminacionNueva != null, fechaTerminacionNueva,
                duracionPeriodoDePruebaNueva, unidadPeriodoDePruebaNueva, EstadoDelContrato.VIGENTE,
                null, null, this.id, archivoNuevo, null, null);
        return nuevo;
    }

    /** CU-038 · registrar la terminación de un contrato vigente, sin que nazca otro. */
    public void terminar(LocalDate fechaEfectiva, MotivoTerminacion motivo) {
        terminar(fechaEfectiva, motivo, null);
    }

    /**
     * Igual que {@link #terminar(LocalDate, MotivoTerminacion)}, pero sin fecha
     * futura (DEC-215): la terminación surte efecto al registrarse. Si el
     * contrato aún no empieza, el límite es su fecha de inicio. Con {@code hoy}
     * nulo no se revisa, como en los contratos históricos (CU-031 FA-02).
     */
    public void terminar(LocalDate fechaEfectiva, MotivoTerminacion motivo, LocalDate hoy) {
        if (estado != EstadoDelContrato.VIGENTE) {
            throw new ReglaDeNegocioViolada("SIN_CONTRATO_VIGENTE",
                    "No hay contrato vigente que terminar.");
        }
        Objects.requireNonNull(motivo, "El motivo de terminación es obligatorio");
        if (motivo == MotivoTerminacion.RENOVACION || motivo == MotivoTerminacion.RETIRO_DEL_EMPLEADO) {
            throw new ReglaDeNegocioViolada("MOTIVO_NO_DISPONIBLE",
                    "Ese motivo lo asigna el propio sistema, no se registra a mano.");
        }
        if (fechaEfectiva.isBefore(fechaInicio)) {
            throw new ReglaDeNegocioViolada("FECHA_ANTERIOR_AL_INICIO",
                    "La fecha de terminación no puede ser anterior a la de inicio del contrato.");
        }
        if (hoy != null && fechaEfectiva.isAfter(hoy.isAfter(fechaInicio) ? hoy : fechaInicio)) {
            throw new ReglaDeNegocioViolada("TERMINACION_EN_FECHA_FUTURA",
                    "La fecha de terminación no puede ser futura. El contrato sigue vigente hasta su fecha "
                    + "y el sistema avisa cuando se acerque. Regístrelo ese día o después.");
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
                tieneVencimiento, fechaTerminacion, duracionPeriodoDePrueba, unidadPeriodoDePrueba, estado,
                motivoTerminacion, fechaTerminacionEfectiva, contratoAnteriorId, archivo, estadoFirma,
                motivoRechazoFirma);
    }

    /** CU-035, DEC-200 · el contrato se envió a firma y el proveedor lo recibió. */
    public void marcarEnviadoAFirma() {
        this.estadoFirma = EstadoDeFirma.PENDIENTE;
        this.motivoRechazoFirma = null;
    }

    /**
     * CU-035, DEC-200 · la solicitud de firma terminó. {@code motivoRechazo}
     * se guarda solo si el resultado es {@link EstadoDeFirma#RECHAZADO}; si el
     * proveedor no dio motivo se deja uno genérico (la base exige motivo con
     * el rechazo). No toca el estado del contrato.
     */
    public void registrarResultadoDeFirma(EstadoDeFirma resultado, String motivoRechazo) {
        Objects.requireNonNull(resultado, "El resultado de la firma es obligatorio");
        if (resultado == EstadoDeFirma.PENDIENTE) {
            throw new IllegalArgumentException("Un resultado de firma no puede ser PENDIENTE");
        }
        this.estadoFirma = resultado;
        if (resultado == EstadoDeFirma.RECHAZADO) {
            String motivo = motivoRechazo == null || motivoRechazo.isBlank()
                    ? "Rechazado por el firmante" : motivoRechazo.strip();
            this.motivoRechazoFirma = motivo.length() > MAXIMO_MOTIVO_FIRMA
                    ? motivo.substring(0, MAXIMO_MOTIVO_FIRMA) : motivo;
        } else {
            this.motivoRechazoFirma = null;
        }
    }

    /**
     * Ampliación de CU-029 (sobre contratos, no documentos) · corrige la
     * duración del periodo de prueba, o lo retira por completo. Mismo
     * criterio que {@code DocumentoEmpleado.corregirVencimiento}: el llamador
     * es responsable de reiniciar los avisos ya emitidos sobre el valor
     * anterior ({@code RegistroDeAvisosDeVencimiento#reiniciarPara}), este
     * método solo cambia el dato.
     */
    public void corregirPeriodoDePrueba(Integer duracionNueva, String unidadNueva) {
        if (estado != EstadoDelContrato.VIGENTE) {
            throw new ReglaDeNegocioViolada("SIN_CONTRATO_VIGENTE",
                    "Solo se corrige el periodo de prueba de un contrato vigente.");
        }
        exigirCoherenciaDePeriodoDePrueba(duracionNueva, unidadNueva);
        exigirPeriodoDePruebaDentroDelContrato(fechaInicio, fechaTerminacion, duracionNueva, unidadNueva);
        this.tienePeriodoDePrueba = duracionNueva != null;
        this.duracionPeriodoDePrueba = duracionNueva;
        this.unidadPeriodoDePrueba = unidadNueva;
    }

    /** DEC-031 · solo un contrato vigente puede mostrarse como vencido; uno terminado ya está resuelto. */
    public boolean estaVencido(LocalDate hoy) {
        return estado == EstadoDelContrato.VIGENTE && tieneVencimiento && fechaTerminacion != null
                && fechaTerminacion.isBefore(hoy);
    }

    /** Derivada de {@link #fechaInicio()} + duración/unidad (DEC-035); vacío si no tiene periodo de prueba. */
    public Optional<LocalDate> fechaFinPeriodoDePrueba() {
        return calcularFechaFinPeriodoDePrueba(fechaInicio, duracionPeriodoDePrueba, unidadPeriodoDePrueba);
    }

    private static Optional<LocalDate> calcularFechaFinPeriodoDePrueba(LocalDate fechaInicio, Integer duracion,
                                                                       String unidad) {
        if (duracion == null) {
            return Optional.empty();
        }
        return Optional.of(switch (unidad) {
            case MESES -> fechaInicio.plusMonths(duracion);
            case DIAS_CALENDARIO -> fechaInicio.plusDays(duracion);
            default -> throw new IllegalStateException("Unidad de periodo de prueba desconocida: " + unidad);
        });
    }

    private static String exigirArea(String valor) {
        if (valor == null || valor.isBlank()) {
            throw new IllegalArgumentException("El área o dependencia es obligatoria (se deriva del cargo)");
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
                    "Un contrato a término indefinido no lleva fecha de terminación.");
        }
        if (!tipo.esIndefinido() && !tieneVencimiento) {
            throw new ReglaDeNegocioViolada("VENCIMIENTO_EXIGIDO",
                    "Este tipo de contrato exige fecha de terminación: sin ella no podría alertar su "
                    + "vencimiento.");
        }
    }

    private static void exigirCoherenciaDeFechas(LocalDate fechaInicio, LocalDate fechaTerminacion) {
        if (fechaTerminacion != null && fechaTerminacion.isBefore(fechaInicio)) {
            throw new ReglaDeNegocioViolada("FECHA_TERMINACION_ANTERIOR_AL_INICIO",
                    "La fecha de terminación no puede ser anterior a la de inicio.");
        }
    }

    /** Ambos o ninguno (igual que {@code tieneVencimiento}/{@code fechaTerminacion}), y la unidad debe ser una válida. */
    private static void exigirCoherenciaDePeriodoDePrueba(Integer duracion, String unidad) {
        if ((duracion != null) != (unidad != null)) {
            throw new ReglaDeNegocioViolada("PERIODO_DE_PRUEBA_INCOHERENTE",
                    "El periodo de prueba necesita la duración y la unidad juntas, o ninguna de las dos.");
        }
        if (duracion != null && duracion <= 0) {
            throw new ReglaDeNegocioViolada("PERIODO_DE_PRUEBA_INCOHERENTE",
                    "La duración del periodo de prueba debe ser mayor que cero.");
        }
        if (unidad != null && !unidad.equals(MESES) && !unidad.equals(DIAS_CALENDARIO)) {
            throw new ReglaDeNegocioViolada("PERIODO_DE_PRUEBA_INCOHERENTE",
                    "La unidad del periodo de prueba debe ser días o meses.");
        }
    }

    /** El periodo de prueba no puede durar más que el contrato mismo, cuando este sí tiene fecha de terminación. */
    private static void exigirPeriodoDePruebaDentroDelContrato(LocalDate fechaInicio, LocalDate fechaTerminacion,
                                                               Integer duracion, String unidad) {
        if (fechaTerminacion == null || duracion == null) {
            return;
        }
        LocalDate fin = calcularFechaFinPeriodoDePrueba(fechaInicio, duracion, unidad).orElseThrow();
        if (fin.isAfter(fechaTerminacion)) {
            throw new ReglaDeNegocioViolada("PERIODO_DE_PRUEBA_MAS_LARGO_QUE_EL_CONTRATO",
                    "El periodo de prueba (hasta " + fin + ") no puede terminar después que el contrato "
                    + "(" + fechaTerminacion + ").");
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
    public boolean tienePeriodoDePrueba()                   { return tienePeriodoDePrueba; }
    public Optional<Integer> duracionPeriodoDePrueba()      { return Optional.ofNullable(duracionPeriodoDePrueba); }
    public Optional<String> unidadPeriodoDePrueba()         { return Optional.ofNullable(unidadPeriodoDePrueba); }
    public EstadoDelContrato estado()                       { return estado; }
    public Optional<MotivoTerminacion> motivoTerminacion()  { return Optional.ofNullable(motivoTerminacion); }
    public Optional<LocalDate> fechaTerminacionEfectiva()   { return Optional.ofNullable(fechaTerminacionEfectiva); }
    public Optional<ContratoId> contratoAnteriorId()        { return Optional.ofNullable(contratoAnteriorId); }
    public Optional<ArchivoAlmacenado> archivo()            { return Optional.ofNullable(archivo); }
    public boolean estaVigente()                            { return estado == EstadoDelContrato.VIGENTE; }
    public Optional<EstadoDeFirma> estadoFirma()            { return Optional.ofNullable(estadoFirma); }
    public Optional<String> motivoRechazoFirma()            { return Optional.ofNullable(motivoRechazoFirma); }
    public boolean pendienteDeFirma()                       { return estadoFirma == EstadoDeFirma.PENDIENTE; }

    @Override
    public String toString() {
        return "Contrato[" + (id == null ? "nuevo" : id) + " empleado=" + empleadoId + " " + tipo + " " + estado + "]";
    }
}
