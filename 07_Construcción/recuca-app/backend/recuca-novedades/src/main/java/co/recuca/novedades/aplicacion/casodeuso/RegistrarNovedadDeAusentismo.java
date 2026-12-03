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
import co.recuca.novedades.aplicacion.puerto.NovedadRepositorio;
import co.recuca.novedades.aplicacion.puerto.PeriodoLaboralVigenteDelEmpleado;
import co.recuca.novedades.dominio.NovedadDeAusentismo;
import co.recuca.novedades.dominio.NovedadId;
import co.recuca.novedades.dominio.TipoDeNovedad;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * CU-040 · Registrar novedad de ausentismo.
 *
 * <p>Trazabilidad: RF-AUS-01, RF-AUS-03 a RF-AUS-05, RF-AUS-09 · RN-07,
 * RN-08 (se refleja de inmediato: CU-051/CU-053 consultan esta tabla
 * directamente, no hay reflejo que sincronizar), RN-11, RN-12, RN-13,
 * RN-16 (el sistema no valida la conformidad legal de la duración), RN-18
 * (la ausencia injustificada, aquí incluida, es siempre de registro
 * manual: el sistema nunca la genera por sí mismo).</p>
 *
 * <h2>FE-03, advertir sin bloquear</h2>
 *
 * <p>{@code confirmarTraslape} es lo que hace real «advierte y solicita
 * confirmación explícita, sin bloquear»: la primera llamada sin confirmar
 * lanza {@code NOVEDAD_TRASLAPADA} (409) si hay otra novedad en curso sobre
 * el mismo periodo; la interfaz muestra la advertencia y reintenta con el
 * indicador en verdadero. Un accidente de trabajo durante unas vacaciones es
 * el caso real que exige no bloquear del todo.</p>
 */
public class RegistrarNovedadDeAusentismo {

    private final NovedadRepositorio novedades;
    private final PeriodoLaboralVigenteDelEmpleado periodoVigente;
    private final Auditor auditor;
    private final GestorDeTransacciones transacciones;
    private final Reloj reloj;

    public RegistrarNovedadDeAusentismo(NovedadRepositorio novedades, PeriodoLaboralVigenteDelEmpleado periodoVigente,
                                        Auditor auditor, GestorDeTransacciones transacciones, Reloj reloj) {
        this.novedades = novedades;
        this.periodoVigente = periodoVigente;
        this.auditor = auditor;
        this.transacciones = transacciones;
        this.reloj = reloj;
    }

    public NovedadDeAusentismo ejecutar(EmpleadoId empleadoId, TipoDeNovedad tipo, LocalDate fechaInicio,
                                        LocalDate fechaFin, BigDecimal diasHabiles, BigDecimal diasTotales,
                                        String motivo, boolean remunerada, boolean confirmarTraslape,
                                        ActorDeLaOperacion actor) {
        return transacciones.enTransaccion(() -> {
            PeriodoLaboralId periodoLaboralId = periodoVigente.de(empleadoId).orElseThrow(
                    () -> new ReglaDeNegocioViolada("EMPLEADO_NO_ACTIVO",
                            "El empleado está retirado; no procede registrar la novedad (RN-11, CU-040 FE-04)."));

            // Construir primero: valida la coherencia de las fechas (FE-02)
            // antes de que la comprobación de traslape las use en una
            // consulta — daterange() rechaza en la propia base un rango con
            // el límite invertido, y ese error no debe llegar antes que el
            // de dominio.
            NovedadDeAusentismo registrada = NovedadDeAusentismo.registrarPorElAdministrador(empleadoId,
                    periodoLaboralId, tipo, fechaInicio, fechaFin, diasHabiles, diasTotales, motivo, remunerada,
                    null, null, reloj.ahora());

            if (!confirmarTraslape && novedades.seSolapaConOtra(empleadoId, fechaInicio, fechaFin)) {
                throw new ReglaDeNegocioViolada("NOVEDAD_TRASLAPADA",
                        "Ya existe una novedad de este empleado en ese periodo (CU-040 FE-03). "
                        + "Confirme para registrarla de todos modos.");
            }

            NovedadDeAusentismo guardada = novedades.guardar(registrada);
            auditar(guardada, actor);
            return guardada;
        });
    }

    private void auditar(NovedadDeAusentismo novedad, ActorDeLaOperacion actor) {
        Instantanea detalle = Instantanea.de()
                .con("tipo", novedad.tipo().name())
                .con("fechaInicio", novedad.fechaInicio().toString())
                .con("fechaFin", novedad.fechaFin().toString())
                .con("diasHabiles", novedad.diasHabiles().orElseThrow())
                .con("diasTotales", novedad.diasTotales().orElseThrow())
                .con("remunerada", novedad.remunerada());

        auditor.registrarConLaOperacion(new AsientoAuditoria(
                AccionAuditable.NOVEDAD_REGISTRADA,
                ResultadoDeLaAccion.EXITOSO,
                "novedad_ausentismo",
                novedad.id().map(NovedadId::valor).orElse(null),
                actor.cuentaId(),
                actor.rol(),
                actor.conCuentaDeRespaldo(),
                novedad.empleadoId(),
                null,
                detalle.json(),
                "El administrador registró una novedad de ausentismo (CU-040)",
                OrigenDelCambio.ADMINISTRADOR,
                null,
                novedad.periodoLaboralId()));
    }
}
