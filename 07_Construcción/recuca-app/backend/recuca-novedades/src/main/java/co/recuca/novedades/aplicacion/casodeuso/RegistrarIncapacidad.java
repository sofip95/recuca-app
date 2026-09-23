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
 * CU-044 · Registrar incapacidad médica expedida.
 *
 * <p>Trazabilidad: RF-AUS-10, RF-AUS-03 · RN-07, RN-08, RN-11, RN-12, RN-16
 * (el sistema no valida si la duración se ajusta a la norma).</p>
 *
 * <h2>Las incapacidades no se solicitan</h2>
 *
 * <p>A diferencia de vacaciones y permisos, se registra una vez expedida
 * (RF-AUS-10): no hay flujo de radicación previa por parte del empleado.
 * {@code entidadExpedidora} es obligatoria aquí y en ningún otro caso de
 * uso — es lo que distingue esta clase de {@link RegistrarNovedadDeAusentismo}
 * en vez de parametrizarla con un campo que las demás novedades no usan.</p>
 */
public class RegistrarIncapacidad {

    private final NovedadRepositorio novedades;
    private final PeriodoLaboralVigenteDelEmpleado periodoVigente;
    private final Auditor auditor;
    private final GestorDeTransacciones transacciones;
    private final Reloj reloj;

    public RegistrarIncapacidad(NovedadRepositorio novedades, PeriodoLaboralVigenteDelEmpleado periodoVigente,
                                Auditor auditor, GestorDeTransacciones transacciones, Reloj reloj) {
        this.novedades = novedades;
        this.periodoVigente = periodoVigente;
        this.auditor = auditor;
        this.transacciones = transacciones;
        this.reloj = reloj;
    }

    public NovedadDeAusentismo ejecutar(EmpleadoId empleadoId, TipoDeNovedad tipo, LocalDate fechaInicio,
                                        LocalDate fechaFin, String entidadExpedidora, BigDecimal diasHabiles,
                                        BigDecimal diasTotales, String codigoEnfermedad, boolean remunerada,
                                        boolean confirmarTraslape, ActorDeLaOperacion actor) {
        if (!TipoDeNovedad.INCAPACIDADES.contains(tipo)) {
            throw new ReglaDeNegocioViolada("TIPO_NO_ES_INCAPACIDAD",
                    "Solo los tres tipos de incapacidad del Anexo E se registran aquí (CU-044 paso 2).");
        }
        if (entidadExpedidora == null || entidadExpedidora.isBlank()) {
            throw new ReglaDeNegocioViolada("ENTIDAD_EXPEDIDORA_OBLIGATORIA",
                    "La entidad que expide la incapacidad es obligatoria (CU-044 paso 3, RF-AUS-10).");
        }

        return transacciones.enTransaccion(() -> {
            PeriodoLaboralId periodoLaboralId = periodoVigente.de(empleadoId).orElseThrow(
                    () -> new ReglaDeNegocioViolada("EMPLEADO_NO_ACTIVO",
                            "El empleado está retirado; no procede el registro (RN-11, CU-044 FE-03)."));

            // Construir primero: valida fechas antes de que el traslape las
            // use en una consulta (mismo motivo que RegistrarNovedadDeAusentismo).
            NovedadDeAusentismo registrada = NovedadDeAusentismo.registrarPorElAdministrador(empleadoId,
                    periodoLaboralId, tipo, fechaInicio, fechaFin, diasHabiles, diasTotales, null, remunerada,
                    codigoEnfermedad, entidadExpedidora, reloj.ahora());

            // FE-02: mismo mecanismo de advertencia-sin-bloqueo que CU-040 FE-03.
            if (!confirmarTraslape && novedades.seSolapaConOtra(empleadoId, fechaInicio, fechaFin)) {
                throw new ReglaDeNegocioViolada("NOVEDAD_TRASLAPADA",
                        "Ya existe una novedad de este empleado en ese periodo (CU-044 FE-02). "
                        + "Confirme para registrarla de todos modos.");
            }

            NovedadDeAusentismo guardada = novedades.guardar(registrada);
            auditar(guardada, actor);
            return guardada;
        });
    }

    private void auditar(NovedadDeAusentismo novedad, ActorDeLaOperacion actor) {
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
                Instantanea.de()
                        .con("tipo", novedad.tipo().name())
                        .con("entidadExpedidora", novedad.entidadExpedidora().orElse(null))
                        .con("diasHabiles", novedad.diasHabiles().orElseThrow())
                        .con("diasTotales", novedad.diasTotales().orElseThrow())
                        .json(),
                "El administrador registró una incapacidad médica expedida (CU-044)",
                OrigenDelCambio.ADMINISTRADOR,
                null,
                novedad.periodoLaboralId()));
    }
}
