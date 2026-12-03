package co.recuca.novedades.dominio;

import co.recuca.compartido.dominio.EmpleadoId;
import co.recuca.compartido.dominio.PeriodoLaboralId;
import co.recuca.compartido.dominio.ReglaDeNegocioViolada;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Objects;
import java.util.Optional;

/**
 * Una novedad de ausentismo del Anexo E (CU-040, DEC-032).
 *
 * <h2>Una sola entidad, máquina de estados (DEC-032)</h2>
 *
 * <p>La solicitud que radica el empleado (CU-039) y la novedad que registra
 * el administrador (CU-040) son el mismo agregado en distinto estado, no dos
 * tablas: {@link #radicarPorElEmpleado} nace {@code PENDIENTE} sin días;
 * {@link #registrarPorElAdministrador} nace {@code APROBADA} con ellos;
 * {@link #aprobarConDias} lleva la primera a la segunda forma.</p>
 *
 * <h2>Los días se digitan, nunca se calculan (RN-12)</h2>
 *
 * <p>Ningún método de esta clase deriva {@code diasHabiles} ni {@code
 * diasTotales} de las fechas. Son exactamente los valores que recibe, sin
 * relación aritmética exigida con {@code fechaInicio}/{@code fechaFin}: RN-12
 * lo prohíbe expresamente, porque el sistema no tiene un calendario laboral
 * con el que resolverla.</p>
 *
 * <h2>«Aprobada» exige días; los otros estados no</h2>
 *
 * <p>Refleja {@code ck_novedad_dias_aprobada} en el dominio: la única forma
 * de llegar a {@code APROBADA} es pasando por un método que exige los dos
 * valores como parámetro. No hay un {@code aprobar()} sin días.</p>
 */
public final class NovedadDeAusentismo {

    private static final int MAXIMO_MOTIVO = 1000;
    private static final int MAXIMO_ENTIDAD_EXPEDIDORA = 160;
    private static final int MAXIMO_MOTIVO_RESOLUCION = 500;

    private final NovedadId id;                    // nulo mientras no se ha persistido
    private final EmpleadoId empleadoId;
    private final PeriodoLaboralId periodoLaboralId;
    private final TipoDeNovedad tipo;
    private final LocalDate fechaInicio;
    private final LocalDate fechaFin;
    private BigDecimal diasHabiles;
    private BigDecimal diasTotales;
    private String motivo;
    private final boolean remunerada;
    private String codigoEnfermedad;
    private String entidadExpedidora;
    private EstadoDeNovedad estado;
    private final OrigenDeNovedad origen;
    private String motivoResolucion;
    private final Instant creadaEn;

    private NovedadDeAusentismo(NovedadId id, EmpleadoId empleadoId, PeriodoLaboralId periodoLaboralId,
                                TipoDeNovedad tipo, LocalDate fechaInicio, LocalDate fechaFin,
                                BigDecimal diasHabiles, BigDecimal diasTotales, String motivo, boolean remunerada,
                                String codigoEnfermedad, String entidadExpedidora, EstadoDeNovedad estado,
                                OrigenDeNovedad origen, String motivoResolucion, Instant creadaEn) {
        this.id = id;
        this.empleadoId = Objects.requireNonNull(empleadoId, "La novedad necesita un empleado");
        this.periodoLaboralId = Objects.requireNonNull(periodoLaboralId,
                "La novedad pertenece a un periodo laboral (criterio C7)");
        this.tipo = Objects.requireNonNull(tipo, "El tipo de novedad es obligatorio (Anexo E)");
        this.fechaInicio = Objects.requireNonNull(fechaInicio, "La fecha de inicio es obligatoria");
        this.fechaFin = Objects.requireNonNull(fechaFin, "La fecha de fin es obligatoria");
        exigirCoherenciaDeFechas(fechaInicio, fechaFin);
        this.diasHabiles = exigirDiasPositivosONulo(diasHabiles, "días hábiles");
        this.diasTotales = exigirDiasPositivosONulo(diasTotales, "días totales");
        this.motivo = recortarOpcional(motivo, MAXIMO_MOTIVO);
        this.remunerada = remunerada;
        this.codigoEnfermedad = codigoEnfermedad;
        this.entidadExpedidora = exigirLongitud(entidadExpedidora, MAXIMO_ENTIDAD_EXPEDIDORA, "La entidad expedidora");
        this.estado = Objects.requireNonNull(estado, "El estado es obligatorio");
        this.origen = Objects.requireNonNull(origen, "El origen es obligatorio");
        exigirDiasSiAprobada(estado, diasHabiles, diasTotales);
        this.motivoResolucion = exigirLongitud(motivoResolucion, MAXIMO_MOTIVO_RESOLUCION, "El motivo de resolución");
        this.creadaEn = Objects.requireNonNull(creadaEn, "El instante de creación es obligatorio");
    }

    /** CU-039 pasos 3 a 5 · el empleado la radica, sin días (RN-12: los digita el administrador al aprobar). */
    public static NovedadDeAusentismo radicarPorElEmpleado(EmpleadoId empleadoId, PeriodoLaboralId periodoLaboralId,
                                                            TipoDeNovedad tipo, LocalDate fechaInicio,
                                                            LocalDate fechaFin, String motivoEmpleado, Instant ahora) {
        if (!TipoDeNovedad.RADICABLES_POR_EL_EMPLEADO.contains(tipo)) {
            throw new ReglaDeNegocioViolada("TIPO_NO_RADICABLE",
                    "El empleado solo puede solicitar vacaciones o permiso (CU-039 paso 2, RF-AUS-06).");
        }
        return new NovedadDeAusentismo(null, empleadoId, periodoLaboralId, tipo, fechaInicio, fechaFin, null, null,
                motivoEmpleado, true, null, null, EstadoDeNovedad.PENDIENTE, OrigenDeNovedad.SOLICITUD_EMPLEADO,
                null, ahora);
    }

    /**
     * CU-040 pasos 6 a 7, CU-044 pasos 5 a 6 · el administrador la registra
     * directamente, ya aprobada y con sus días.
     */
    public static NovedadDeAusentismo registrarPorElAdministrador(EmpleadoId empleadoId,
                                                                   PeriodoLaboralId periodoLaboralId,
                                                                   TipoDeNovedad tipo, LocalDate fechaInicio,
                                                                   LocalDate fechaFin, BigDecimal diasHabiles,
                                                                   BigDecimal diasTotales, String motivo,
                                                                   boolean remunerada, String codigoEnfermedad,
                                                                   String entidadExpedidora, Instant ahora) {
        exigirDiasParaRegistroDirecto(fechaInicio, fechaFin, diasHabiles, diasTotales);
        return new NovedadDeAusentismo(null, empleadoId, periodoLaboralId, tipo, fechaInicio, fechaFin, diasHabiles,
                diasTotales, motivo, remunerada, codigoEnfermedad, entidadExpedidora, EstadoDeNovedad.APROBADA,
                OrigenDeNovedad.ADMINISTRADOR, null, ahora);
    }

    /** Reconstrucción desde la base; no revalida (mismo criterio que {@code Contrato.rehidratar}, DEC-157). */
    public static NovedadDeAusentismo rehidratar(NovedadId id, EmpleadoId empleadoId,
                                                 PeriodoLaboralId periodoLaboralId, TipoDeNovedad tipo,
                                                 LocalDate fechaInicio, LocalDate fechaFin, BigDecimal diasHabiles,
                                                 BigDecimal diasTotales, String motivo, boolean remunerada,
                                                 String codigoEnfermedad, String entidadExpedidora,
                                                 EstadoDeNovedad estado, OrigenDeNovedad origen,
                                                 String motivoResolucion, Instant creadaEn) {
        return new NovedadDeAusentismo(Objects.requireNonNull(id, "Una novedad rehidratada tiene identificador"),
                empleadoId, periodoLaboralId, tipo, fechaInicio, fechaFin, diasHabiles, diasTotales, motivo,
                remunerada, codigoEnfermedad, entidadExpedidora, estado, origen, motivoResolucion, creadaEn);
    }

    /** CU-041 paso 4 · aprueba una solicitud pendiente, con los días que el administrador completa. */
    public void aprobarConDias(BigDecimal diasHabiles, BigDecimal diasTotales) {
        exigirPendiente("CU-041 FE-02");
        exigirDiasParaRegistroDirecto(fechaInicio, fechaFin, diasHabiles, diasTotales);
        this.estado = EstadoDeNovedad.APROBADA;
        this.diasHabiles = diasHabiles;
        this.diasTotales = diasTotales;
    }

    /** CU-041 paso 5 · rechaza una solicitud pendiente, con motivo conservado. */
    public void rechazar(String motivo) {
        exigirPendiente("CU-041 FE-02");
        if (motivo == null || motivo.isBlank()) {
            throw new ReglaDeNegocioViolada("MOTIVO_OBLIGATORIO", "El rechazo exige un motivo conservado (RN-19).");
        }
        this.estado = EstadoDeNovedad.RECHAZADA;
        this.motivoResolucion = exigirLongitud(motivo.strip(), MAXIMO_MOTIVO_RESOLUCION, "El motivo de resolución");
    }

    /** RN-14 · solo aplicable a lo {@code PENDIENTE} (ver {@link EstadoDeNovedad#esCancelablePorRetiro()}). */
    public void cancelarPorRetiro() {
        if (!estado.esCancelablePorRetiro()) {
            throw new ReglaDeNegocioViolada("NO_CANCELABLE",
                    "Solo una solicitud pendiente se cancela por retiro (RN-14).");
        }
        this.estado = EstadoDeNovedad.CANCELADA_POR_RETIRO;
    }

    private void exigirPendiente(String criterio) {
        if (estado != EstadoDeNovedad.PENDIENTE) {
            throw new ReglaDeNegocioViolada("SOLICITUD_NO_PENDIENTE",
                    "La solicitud ya no está pendiente de aprobación (" + criterio + ").");
        }
    }

    private static void exigirCoherenciaDeFechas(LocalDate fechaInicio, LocalDate fechaFin) {
        if (fechaFin.isBefore(fechaInicio)) {
            throw new ReglaDeNegocioViolada("FECHAS_INCOHERENTES",
                    "La fecha de fin no puede ser anterior a la de inicio (CU-040 FE-02).");
        }
    }

    private static BigDecimal exigirDiasPositivosONulo(BigDecimal dias, String etiqueta) {
        if (dias != null && dias.signum() <= 0) {
            throw new ReglaDeNegocioViolada("DIAS_NO_POSITIVOS",
                    "Los " + etiqueta + " deben ser un valor positivo.");
        }
        return dias;
    }

    /**
     * RN-12 deja los días como se digitan, sin recalcularlos; pero tienen que
     * caber en las fechas (DEC-208): los totales, en los días calendario del
     * rango, y los hábiles, en los totales. Solo al registrar o aprobar: una
     * novedad ya guardada se rehidrata tal cual.
     */
    private static void exigirDiasParaRegistroDirecto(LocalDate fechaInicio, LocalDate fechaFin,
                                                      BigDecimal diasHabiles, BigDecimal diasTotales) {
        if (diasHabiles == null || diasTotales == null) {
            throw new ReglaDeNegocioViolada("DIAS_OBLIGATORIOS",
                    "Los días hábiles y totales son obligatorios al registrar o aprobar una novedad "
                    + "(ck_novedad_dias_aprobada).");
        }
        exigirDiasPositivosONulo(diasHabiles, "días hábiles");
        exigirDiasPositivosONulo(diasTotales, "días totales");
        exigirCoherenciaDeFechas(fechaInicio, fechaFin);
        BigDecimal diasDelRango = BigDecimal.valueOf(ChronoUnit.DAYS.between(fechaInicio, fechaFin) + 1);
        if (diasTotales.compareTo(diasDelRango) > 0) {
            throw new ReglaDeNegocioViolada("DIAS_FUERA_DEL_RANGO",
                    "Los días totales (" + diasTotales.stripTrailingZeros().toPlainString()
                    + ") no pueden superar los " + diasDelRango + " días calendario entre la fecha de inicio "
                    + "y la de fin (DEC-208).");
        }
        if (diasHabiles.compareTo(diasTotales) > 0) {
            throw new ReglaDeNegocioViolada("DIAS_FUERA_DEL_RANGO",
                    "Los días hábiles no pueden superar los días totales (DEC-208).");
        }
    }

    private static void exigirDiasSiAprobada(EstadoDeNovedad estado, BigDecimal diasHabiles, BigDecimal diasTotales) {
        if (estado == EstadoDeNovedad.APROBADA && (diasHabiles == null || diasTotales == null)) {
            throw new ReglaDeNegocioViolada("DIAS_OBLIGATORIOS",
                    "Una novedad aprobada exige días hábiles y totales (ck_novedad_dias_aprobada).");
        }
    }

    private static String recortarOpcional(String valor, int maximo) {
        if (valor == null || valor.isBlank()) {
            return null;
        }
        String recortado = valor.strip();
        return recortado.length() > maximo ? recortado.substring(0, maximo) : recortado;
    }

    private static String exigirLongitud(String valor, int maximo, String etiqueta) {
        if (valor == null) {
            return null;
        }
        String recortado = valor.strip();
        if (recortado.isEmpty()) {
            return null;
        }
        if (recortado.length() > maximo) {
            throw new ReglaDeNegocioViolada("VALOR_DEMASIADO_LARGO", etiqueta + " no puede superar " + maximo
                    + " caracteres.");
        }
        return recortado;
    }

    public Optional<NovedadId> id()                { return Optional.ofNullable(id); }
    public EmpleadoId empleadoId()                 { return empleadoId; }
    public PeriodoLaboralId periodoLaboralId()     { return periodoLaboralId; }
    public TipoDeNovedad tipo()                    { return tipo; }
    public LocalDate fechaInicio()                 { return fechaInicio; }
    public LocalDate fechaFin()                    { return fechaFin; }
    public Optional<BigDecimal> diasHabiles()      { return Optional.ofNullable(diasHabiles); }
    public Optional<BigDecimal> diasTotales()      { return Optional.ofNullable(diasTotales); }
    public Optional<String> motivo()               { return Optional.ofNullable(motivo); }
    public boolean remunerada()                    { return remunerada; }
    public Optional<String> codigoEnfermedad()     { return Optional.ofNullable(codigoEnfermedad); }
    public Optional<String> entidadExpedidora()    { return Optional.ofNullable(entidadExpedidora); }
    public EstadoDeNovedad estado()                { return estado; }
    public OrigenDeNovedad origen()                { return origen; }
    public Optional<String> motivoResolucion()     { return Optional.ofNullable(motivoResolucion); }
    public Instant creadaEn()                      { return creadaEn; }

    @Override
    public String toString() {
        return "NovedadDeAusentismo[" + (id == null ? "nueva" : id) + " empleado=" + empleadoId + " " + tipo + " "
                + estado + "]";
    }
}
