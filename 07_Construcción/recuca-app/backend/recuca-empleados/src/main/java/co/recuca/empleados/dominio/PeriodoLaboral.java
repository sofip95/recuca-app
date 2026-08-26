package co.recuca.empleados.dominio;

import co.recuca.compartido.dominio.EmpleadoId;
import co.recuca.compartido.dominio.PeriodoLaboralId;
import co.recuca.compartido.dominio.ReglaDeNegocioViolada;

import java.time.LocalDate;
import java.util.Objects;
import java.util.Optional;

/**
 * El vínculo laboral de una persona con la empresa (RF-EMP-12, DEC-023).
 *
 * <h2>Por qué existe esta entidad y no basta con el empleado</h2>
 *
 * <p>Quien reingresa no genera un empleado nuevo —la cédula es única (RN-01)—,
 * pero tampoco arrastra los documentos, contratos y capacitaciones del vínculo
 * anterior (RN-13). El periodo laboral es lo que hace barato ese archivado:
 * cerrar un vínculo es un cambio de estado en una fila, no una transacción sobre
 * diez tablas (criterio C7 del modelo de datos).</p>
 *
 * <h2>Quién lo abre y quién lo cierra (DEC-076)</h2>
 *
 * <p>Ningún caso de uso lo decía, y era el agujero más peligroso de M02:
 * {@code uq_periodo_uno_vigente} garantiza <b>a lo sumo</b> un periodo vigente
 * por empleado, no <b>al menos</b> uno. La base habría aceptado sin protestar un
 * empleado activo sin periodo laboral, y el síntoma no habría aparecido aquí sino
 * mucho después, en M03 o en M04, cuando un documento no supiera a qué vínculo
 * pertenece.</p>
 *
 * <ul>
 *   <li><b>CU-007</b> abre el número 1 con la fecha de ingreso.</li>
 *   <li><b>CU-017</b> cierra el vigente al registrar el retiro.</li>
 *   <li><b>CU-127</b> abre el consecutivo siguiente con la fecha del reingreso.</li>
 * </ul>
 *
 * <p>La fecha de ingreso <b>sí se captura</b>: lo que RN-21 prohíbe es
 * duplicarla en la ficha del empleado, no capturarla. Vive aquí y la ficha la
 * muestra derivada, desde {@code reportes.v_ficha_empleado}.</p>
 *
 * <h2>Un periodo cerrado no se reabre</h2>
 *
 * <p>En ninguna circunstancia (RN-13). Por eso no hay ningún método que devuelva
 * el estado a VIGENTE: si el vínculo se reanuda, se abre uno nuevo, y esa es
 * justamente la información que el histórico conserva.</p>
 */
public final class PeriodoLaboral {

    /** El primer vínculo de una persona con la empresa. Lo abre CU-007. */
    public static final int PRIMER_VINCULO = 1;

    private final PeriodoLaboralId id;      // nulo mientras no se ha persistido
    private final EmpleadoId empleadoId;
    private final int numeroVinculo;
    private final LocalDate fechaInicio;
    private EstadoDelPeriodo estado;
    private LocalDate fechaRetiro;
    private MotivoDeRetiro motivoRetiro;
    private String observacionesRetiro;

    private PeriodoLaboral(PeriodoLaboralId id, EmpleadoId empleadoId, int numeroVinculo,
                           LocalDate fechaInicio, EstadoDelPeriodo estado, LocalDate fechaRetiro,
                           MotivoDeRetiro motivoRetiro, String observacionesRetiro) {
        this.id = id;
        this.empleadoId = empleadoId;
        this.numeroVinculo = numeroVinculo;
        this.fechaInicio = fechaInicio;
        this.estado = estado;
        this.fechaRetiro = fechaRetiro;
        this.motivoRetiro = motivoRetiro;
        this.observacionesRetiro = observacionesRetiro;
    }

    /**
     * Abre un vínculo (CU-007 para el número 1, CU-127 para los siguientes).
     *
     * <p>El empleado puede no tener identificador todavía: en CU-007, la ficha y
     * su primer periodo se crean en la misma transacción y el identificador solo
     * existe después de insertar la ficha. Por eso {@code empleadoId} se admite
     * nulo aquí y lo completa el repositorio, igual que hace con el suyo.</p>
     */
    public static PeriodoLaboral abrir(EmpleadoId empleadoId, int numeroVinculo,
                                       LocalDate fechaInicio) {
        if (numeroVinculo < PRIMER_VINCULO) {
            throw new ReglaDeNegocioViolada("NUMERO_DE_VINCULO_INVALIDO",
                    "El número de vínculo empieza en " + PRIMER_VINCULO + ".");
        }
        Objects.requireNonNull(fechaInicio, "La fecha de ingreso del periodo es obligatoria");
        return new PeriodoLaboral(null, empleadoId, numeroVinculo, fechaInicio,
                EstadoDelPeriodo.VIGENTE, null, null, null);
    }

    /** El primer vínculo, que es el que abre CU-007 con la fecha de ingreso. */
    public static PeriodoLaboral primero(EmpleadoId empleadoId, LocalDate fechaDeIngreso) {
        return abrir(empleadoId, PRIMER_VINCULO, fechaDeIngreso);
    }

    public static PeriodoLaboral rehidratar(PeriodoLaboralId id, EmpleadoId empleadoId,
                                            int numeroVinculo, LocalDate fechaInicio,
                                            EstadoDelPeriodo estado, LocalDate fechaRetiro,
                                            MotivoDeRetiro motivoRetiro, String observacionesRetiro) {
        return new PeriodoLaboral(id, empleadoId, numeroVinculo, fechaInicio, estado,
                fechaRetiro, motivoRetiro, observacionesRetiro);
    }

    /**
     * CU-017 · cierra el vínculo.
     *
     * <p>Vive aquí desde esta tanda aunque CU-017 llegue después, porque un
     * agregado que solo se sabe abrir tiene el ciclo de vida escrito a medias y
     * la prueba del ciclo completo —abrir, cerrar, abrir el siguiente— no podría
     * escribirse. Esa prueba es una de las tres que el documento de arranque
     * declara imprescindibles, porque es lo único que vigila lo que la base no
     * vigila.</p>
     */
    public void cerrar(LocalDate fechaRetiro, MotivoDeRetiro motivo, String observaciones) {
        if (estado == EstadoDelPeriodo.CERRADO) {
            throw new ReglaDeNegocioViolada("PERIODO_YA_CERRADO",
                    "El periodo laboral ya está cerrado y no se reabre (RN-13, CU-017 FE-01).");
        }
        Objects.requireNonNull(fechaRetiro, "La fecha de retiro es obligatoria (CU-017 paso 2)");
        Objects.requireNonNull(motivo, "El motivo del retiro es obligatorio (CU-017 paso 2)");
        if (fechaRetiro.isBefore(fechaInicio)) {
            throw new ReglaDeNegocioViolada("RETIRO_ANTERIOR_AL_INGRESO",
                    "La fecha de retiro no puede ser anterior a la de ingreso (CU-017 FE-02).");
        }
        this.estado = EstadoDelPeriodo.CERRADO;
        this.fechaRetiro = fechaRetiro;
        this.motivoRetiro = motivo;
        this.observacionesRetiro = Textos.opcional(observaciones, "observaciones del retiro", 500);
    }

    public Optional<PeriodoLaboralId> id()      { return Optional.ofNullable(id); }
    public Optional<EmpleadoId> empleadoId()    { return Optional.ofNullable(empleadoId); }
    public int numeroVinculo()                  { return numeroVinculo; }
    public LocalDate fechaInicio()              { return fechaInicio; }
    public EstadoDelPeriodo estado()            { return estado; }
    public boolean estaVigente()                { return estado.estaVigente(); }
    public Optional<LocalDate> fechaRetiro()    { return Optional.ofNullable(fechaRetiro); }
    public Optional<MotivoDeRetiro> motivoRetiro() { return Optional.ofNullable(motivoRetiro); }
    public Optional<String> observacionesRetiro()  { return Optional.ofNullable(observacionesRetiro); }

    @Override
    public String toString() {
        return "PeriodoLaboral[id=" + id + ", empleado=" + empleadoId
                + ", vinculo=" + numeroVinculo + ", estado=" + estado + "]";
    }
}
