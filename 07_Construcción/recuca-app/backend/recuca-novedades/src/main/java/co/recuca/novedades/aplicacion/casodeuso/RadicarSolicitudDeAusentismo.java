package co.recuca.novedades.aplicacion.casodeuso;

import co.recuca.compartido.auditoria.AccionAuditable;
import co.recuca.compartido.auditoria.AsientoAuditoria;
import co.recuca.compartido.auditoria.Auditor;
import co.recuca.compartido.auditoria.Instantanea;
import co.recuca.compartido.dominio.EmpleadoId;
import co.recuca.compartido.dominio.GestorDeTransacciones;
import co.recuca.compartido.dominio.PeriodoLaboralId;
import co.recuca.compartido.auditoria.ResultadoDeLaAccion;
import co.recuca.compartido.dominio.ReglaDeNegocioViolada;
import co.recuca.compartido.dominio.Reloj;
import co.recuca.novedades.aplicacion.puerto.ActorDeLaOperacion;
import co.recuca.novedades.aplicacion.puerto.NotificadorDeAusentismo;
import co.recuca.novedades.aplicacion.puerto.NovedadRepositorio;
import co.recuca.novedades.aplicacion.puerto.PeriodoLaboralVigenteDelEmpleado;
import co.recuca.novedades.dominio.NovedadDeAusentismo;
import co.recuca.novedades.dominio.NovedadId;
import co.recuca.novedades.dominio.TipoDeNovedad;

import java.time.LocalDate;

/**
 * CU-039 · Radicar solicitud de ausentismo.
 *
 * <p>Trazabilidad: RF-AUS-06 · RN-07, RN-09 (el empleado no ve su saldo al
 * solicitar — este caso de uso no lo expone en ningún punto), RN-12 (sin
 * días: los digita el administrador al aprobar, CU-041).</p>
 *
 * <p>El empleado sale de la sesión, no del cuerpo de la petición (mismo
 * criterio que CU-012 de M02, DEC-089).</p>
 */
public class RadicarSolicitudDeAusentismo {

    private final NovedadRepositorio novedades;
    private final PeriodoLaboralVigenteDelEmpleado periodoVigente;
    private final NotificadorDeAusentismo notificador;
    private final Auditor auditor;
    private final GestorDeTransacciones transacciones;
    private final Reloj reloj;
    private final RevisionDeFechas revision;

    public RadicarSolicitudDeAusentismo(NovedadRepositorio novedades, PeriodoLaboralVigenteDelEmpleado periodoVigente,
                                        NotificadorDeAusentismo notificador, Auditor auditor,
                                        GestorDeTransacciones transacciones, Reloj reloj) {
        this.novedades = novedades;
        this.periodoVigente = periodoVigente;
        this.notificador = notificador;
        this.auditor = auditor;
        this.transacciones = transacciones;
        this.reloj = reloj;
        this.revision = new RevisionDeFechas(novedades, periodoVigente);
    }

    public NovedadDeAusentismo ejecutar(EmpleadoId empleadoDeLaSesion, TipoDeNovedad tipo, LocalDate fechaInicio,
                                        LocalDate fechaFin, String motivo, boolean confirmarTraslape,
                                        ActorDeLaOperacion actor) {
        NovedadDeAusentismo creada = transacciones.enTransaccion(() -> {
            PeriodoLaboralId periodoLaboralId = periodoVigente.de(empleadoDeLaSesion).orElseThrow(
                    () -> new ReglaDeNegocioViolada("EMPLEADO_NO_ACTIVO",
                            "El vínculo del empleado no está vigente."));

            NovedadDeAusentismo radicada = NovedadDeAusentismo.radicarPorElEmpleado(empleadoDeLaSesion,
                    periodoLaboralId, tipo, fechaInicio, fechaFin, motivo, reloj.ahora());
            revision.exigir(empleadoDeLaSesion, fechaInicio, fechaFin, reloj.hoy(), confirmarTraslape);
            NovedadDeAusentismo guardada = novedades.guardar(radicada);
            auditar(guardada, actor);
            return guardada;
        });

        // Paso 6, fuera de la transacción de escritura: mismo criterio que el
        // resto de los ciclos de solicitud (M02/M03, DEC-164) — la
        // notificación es un efecto posterior, no una condición para que la
        // radicación en sí se confirme.
        notificador.pendienteDeAprobacion(creada, actor);
        return creada;
    }

    private void auditar(NovedadDeAusentismo solicitud, ActorDeLaOperacion actor) {
        Instantanea detalle = Instantanea.de()
                .con("tipo", solicitud.tipo().name())
                .con("fechaInicio", solicitud.fechaInicio().toString())
                .con("fechaFin", solicitud.fechaFin().toString())
                .con("estado", solicitud.estado().name());
        solicitud.motivo().ifPresent(m -> detalle.con("motivo", m));

        auditor.registrarConLaOperacion(new AsientoAuditoria(
                AccionAuditable.NOVEDAD_RADICADA,
                ResultadoDeLaAccion.EXITOSO,
                "novedad_ausentismo",
                solicitud.id().map(NovedadId::valor).orElse(null),
                actor.cuentaId(),
                actor.rol(),
                actor.conCuentaDeRespaldo(),
                solicitud.empleadoId(),
                null,
                detalle.json(),
                "El empleado radicó una solicitud de ausentismo, pendiente de aprobación",
                null,
                null,
                solicitud.periodoLaboralId()));
    }
}
