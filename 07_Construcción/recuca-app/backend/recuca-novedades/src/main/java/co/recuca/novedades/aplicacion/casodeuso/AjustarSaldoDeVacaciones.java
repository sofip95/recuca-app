package co.recuca.novedades.aplicacion.casodeuso;

import co.recuca.compartido.auditoria.AccionAuditable;
import co.recuca.compartido.auditoria.AsientoAuditoria;
import co.recuca.compartido.auditoria.Auditor;
import co.recuca.compartido.auditoria.Instantanea;
import co.recuca.compartido.auditoria.OrigenDelCambio;
import co.recuca.compartido.auditoria.ResultadoDeLaAccion;
import co.recuca.compartido.dominio.EmpleadoId;
import co.recuca.compartido.dominio.GestorDeTransacciones;
import co.recuca.compartido.dominio.PeriodoLaboralId;
import co.recuca.compartido.dominio.ReglaDeNegocioViolada;
import co.recuca.compartido.dominio.Reloj;
import co.recuca.novedades.aplicacion.puerto.ActorDeLaOperacion;
import co.recuca.novedades.aplicacion.puerto.PeriodoLaboralVigenteDelEmpleado;
import co.recuca.novedades.aplicacion.puerto.SaldoDeVacacionesRepositorio;
import co.recuca.novedades.dominio.SaldoDeVacaciones;

import java.math.BigDecimal;

/**
 * CU-045 · Registrar y consultar saldo de vacaciones.
 *
 * <p>Trazabilidad: RF-AUS-13 · RN-07, RN-09 (visible solo para el
 * administrador — este caso de uso no tiene variante para el empleado),
 * RN-11, RN-15 (el sistema no causa, no prorratea ni descuenta: solo
 * almacena y audita).</p>
 *
 * <p>Independiente del registro de novedades: tomar vacaciones no modifica
 * el saldo, y ajustar el saldo no crea ninguna novedad. {@link #consultar}
 * es también FA-01 (referencia desde CU-040/CU-041), que no permite
 * modificarlo en ese contexto — el llamador simplemente no invoca {@link
 * #ajustar}.</p>
 */
public class AjustarSaldoDeVacaciones {

    private final SaldoDeVacacionesRepositorio saldos;
    private final PeriodoLaboralVigenteDelEmpleado periodoVigente;
    private final Auditor auditor;
    private final GestorDeTransacciones transacciones;
    private final Reloj reloj;

    public AjustarSaldoDeVacaciones(SaldoDeVacacionesRepositorio saldos, PeriodoLaboralVigenteDelEmpleado periodoVigente,
                                    Auditor auditor, GestorDeTransacciones transacciones, Reloj reloj) {
        this.saldos = saldos;
        this.periodoVigente = periodoVigente;
        this.auditor = auditor;
        this.transacciones = transacciones;
        this.reloj = reloj;
    }

    /** Paso 2 · el saldo vigente, en cero si el periodo todavía no tiene fila. */
    public SaldoDeVacaciones consultar(EmpleadoId empleadoId) {
        PeriodoLaboralId periodoLaboralId = periodoVigenteDe(empleadoId);
        return saldos.de(periodoLaboralId).orElseGet(() -> SaldoDeVacaciones.enCero(empleadoId, periodoLaboralId,
                reloj.ahora()));
    }

    /** Pasos 3 a 6 · sustituye el saldo por el valor digitado, con auditoría del valor anterior. */
    public SaldoDeVacaciones ajustar(EmpleadoId empleadoId, BigDecimal diasNuevos, String observacion,
                                     ActorDeLaOperacion actor) {
        return transacciones.enTransaccion(() -> {
            PeriodoLaboralId periodoLaboralId = periodoVigenteDe(empleadoId);
            SaldoDeVacaciones saldo = saldos.de(periodoLaboralId)
                    .orElseGet(() -> SaldoDeVacaciones.enCero(empleadoId, periodoLaboralId, reloj.ahora()));

            BigDecimal anterior = saldo.diasDisponibles();
            saldo.ajustar(diasNuevos, observacion, reloj.ahora());
            SaldoDeVacaciones guardado = saldos.guardar(saldo);
            auditar(guardado, anterior, actor);
            return guardado;
        });
    }

    private PeriodoLaboralId periodoVigenteDe(EmpleadoId empleadoId) {
        return periodoVigente.de(empleadoId).orElseThrow(
                () -> new ReglaDeNegocioViolada("EMPLEADO_NO_ACTIVO",
                        "El empleado está retirado; no procede el ajuste (RN-11, CU-045 FE-02)."));
    }

    private void auditar(SaldoDeVacaciones saldo, BigDecimal anterior, ActorDeLaOperacion actor) {
        auditor.registrarConLaOperacion(new AsientoAuditoria(
                AccionAuditable.SALDO_DE_VACACIONES_AJUSTADO,
                ResultadoDeLaAccion.EXITOSO,
                "saldo_vacaciones",
                saldo.periodoLaboralId().valor(),
                actor.cuentaId(),
                actor.rol(),
                actor.conCuentaDeRespaldo(),
                saldo.empleadoId(),
                Instantanea.de().con("diasDisponibles", anterior).json(),
                Instantanea.de().con("diasDisponibles", saldo.diasDisponibles())
                        .con("observacion", saldo.observacion().orElse(null)).json(),
                "Ajuste del saldo de vacaciones (CU-045)",
                OrigenDelCambio.ADMINISTRADOR,
                null,
                saldo.periodoLaboralId()));
    }
}
