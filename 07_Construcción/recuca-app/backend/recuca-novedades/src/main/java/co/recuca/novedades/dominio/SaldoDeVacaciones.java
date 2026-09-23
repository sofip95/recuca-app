package co.recuca.novedades.dominio;

import co.recuca.compartido.dominio.EmpleadoId;
import co.recuca.compartido.dominio.PeriodoLaboralId;
import co.recuca.compartido.dominio.ReglaDeNegocioViolada;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

/**
 * El saldo de vacaciones de un empleado, administrado manualmente (CU-045,
 * RF-AUS-13, RN-15).
 *
 * <h2>Tres columnas útiles y ninguna lógica</h2>
 *
 * <p>Coincide con el comentario del esquema físico: este objeto no causa, no
 * prorratea y no descuenta. {@link #ajustar} sustituye el valor por el que
 * digita el administrador; el historial de ajustes no vive aquí sino en
 * {@code compartido.registro_auditoria} (CU-045 paso 2), porque duplicarlo
 * crearía dos fuentes de verdad.</p>
 *
 * <h2>Pertenece al periodo laboral, no al empleado directamente</h2>
 *
 * <p>{@code uq_saldo_periodo} es única por {@code periodo_laboral_id}: un
 * reingreso abre un periodo nuevo y por tanto parte de saldo cero (RN-13),
 * en vez de heredar el saldo del vínculo anterior.</p>
 */
public final class SaldoDeVacaciones {

    private static final int MAXIMO_OBSERVACION = 500;

    private final EmpleadoId empleadoId;
    private final PeriodoLaboralId periodoLaboralId;
    private BigDecimal diasDisponibles;
    private String observacion;
    private Instant actualizadoEn;

    private SaldoDeVacaciones(EmpleadoId empleadoId, PeriodoLaboralId periodoLaboralId, BigDecimal diasDisponibles,
                              String observacion, Instant actualizadoEn) {
        this.empleadoId = Objects.requireNonNull(empleadoId, "El saldo necesita un empleado");
        this.periodoLaboralId = Objects.requireNonNull(periodoLaboralId, "El saldo pertenece a un periodo laboral");
        this.diasDisponibles = exigirNoNegativo(diasDisponibles);
        this.observacion = recortarOpcional(observacion);
        this.actualizadoEn = Objects.requireNonNull(actualizadoEn, "Falta el instante de actualización");
    }

    /** CU-045 · saldo inicial en cero, para un periodo laboral que todavía no tiene fila (RN-13). */
    public static SaldoDeVacaciones enCero(EmpleadoId empleadoId, PeriodoLaboralId periodoLaboralId, Instant ahora) {
        return new SaldoDeVacaciones(empleadoId, periodoLaboralId, BigDecimal.ZERO, null, ahora);
    }

    /** Reconstrucción desde la base; no revalida (DEC-157). */
    public static SaldoDeVacaciones rehidratar(EmpleadoId empleadoId, PeriodoLaboralId periodoLaboralId,
                                               BigDecimal diasDisponibles, String observacion, Instant actualizadoEn) {
        return new SaldoDeVacaciones(empleadoId, periodoLaboralId, diasDisponibles, observacion, actualizadoEn);
    }

    /** CU-045 pasos 3 a 5 · sustituye el saldo por el valor digitado. Sin restricciones de negocio (criterio 1). */
    public void ajustar(BigDecimal diasNuevos, String observacionNueva, Instant ahora) {
        this.diasDisponibles = exigirNoNegativo(diasNuevos);
        this.observacion = recortarOpcional(observacionNueva);
        this.actualizadoEn = Objects.requireNonNull(ahora, "Falta el instante de actualización");
    }

    private static BigDecimal exigirNoNegativo(BigDecimal valor) {
        if (valor == null) {
            throw new ReglaDeNegocioViolada("SALDO_OBLIGATORIO", "El saldo de vacaciones es obligatorio.");
        }
        if (valor.signum() < 0) {
            throw new ReglaDeNegocioViolada("SALDO_NEGATIVO", "El saldo no puede ser negativo (CU-045 FE-01).");
        }
        return valor;
    }

    private static String recortarOpcional(String valor) {
        if (valor == null || valor.isBlank()) {
            return null;
        }
        String recortada = valor.strip();
        return recortada.length() > MAXIMO_OBSERVACION ? recortada.substring(0, MAXIMO_OBSERVACION) : recortada;
    }

    public EmpleadoId empleadoId()               { return empleadoId; }
    public PeriodoLaboralId periodoLaboralId()   { return periodoLaboralId; }
    public BigDecimal diasDisponibles()          { return diasDisponibles; }
    public Optional<String> observacion()        { return Optional.ofNullable(observacion); }
    public Instant actualizadoEn()               { return actualizadoEn; }

    @Override
    public String toString() {
        return "SaldoDeVacaciones[empleado=" + empleadoId + " periodo=" + periodoLaboralId
                + " dias=" + diasDisponibles + "]";
    }
}
