package co.recuca.novedades.aplicacion.casodeuso;

import co.recuca.compartido.auditoria.AccionAuditable;
import co.recuca.compartido.auditoria.AsientoAuditoria;
import co.recuca.compartido.auditoria.Auditor;
import co.recuca.compartido.auditoria.Instantanea;
import co.recuca.compartido.auditoria.OrigenDelCambio;
import co.recuca.compartido.auditoria.ResultadoDeLaAccion;
import co.recuca.compartido.dominio.GestorDeTransacciones;
import co.recuca.compartido.dominio.RecursoNoEncontrado;
import co.recuca.compartido.dominio.ReglaDeNegocioViolada;
import co.recuca.novedades.aplicacion.puerto.ActorDeLaOperacion;
import co.recuca.novedades.aplicacion.puerto.NotificadorDeAusentismo;
import co.recuca.novedades.aplicacion.puerto.NovedadRepositorio;
import co.recuca.novedades.dominio.EstadoDeNovedad;
import co.recuca.novedades.dominio.NovedadDeAusentismo;
import co.recuca.novedades.dominio.NovedadId;

import java.math.BigDecimal;
import java.util.List;

/**
 * CU-041 · Aprobar o rechazar solicitud de ausentismo.
 *
 * <p>Trazabilidad: RF-AUS-06, RF-AUS-09 · RN-07, RN-12 (los días se digitan
 * al aprobar, no antes), RN-14, RN-15 (aprobar vacaciones no descuenta el
 * saldo — este caso de uso no lo toca), RN-19.</p>
 *
 * <p>Aprobar y rechazar comparten todo lo que hay antes de decidir: buscar,
 * comprobar que sigue pendiente y auditar (mismo motivo que {@code
 * ResolverSolicitudDeActualizacion} de M02 y {@code ResolverSolicitudDeCarga}
 * de M03 los unen en una clase).</p>
 */
public class ResolverSolicitudDeAusentismo {

    private final NovedadRepositorio novedades;
    private final NotificadorDeAusentismo notificador;
    private final Auditor auditor;
    private final GestorDeTransacciones transacciones;

    public ResolverSolicitudDeAusentismo(NovedadRepositorio novedades, NotificadorDeAusentismo notificador,
                                         Auditor auditor, GestorDeTransacciones transacciones) {
        this.novedades = novedades;
        this.notificador = notificador;
        this.auditor = auditor;
        this.transacciones = transacciones;
    }

    /** Paso 1 · la bandeja de lo que espera decisión. */
    public List<NovedadDeAusentismo> pendientes() {
        return novedades.pendientesDeAprobacion();
    }

    public NovedadDeAusentismo consultar(NovedadId id) {
        return buscar(id);
    }

    /**
     * Paso 4 · aprobada, con los días que el administrador completa.
     *
     * @param confirmarTraslape si ya hay otra ausencia aprobada en esas fechas, se
     *        advierte con 409 y solo se aprueba al confirmar (DEC-214)
     */
    public NovedadDeAusentismo aprobar(NovedadId id, BigDecimal diasHabiles, BigDecimal diasTotales,
                                       boolean confirmarTraslape, ActorDeLaOperacion actor) {
        NovedadDeAusentismo guardada = transacciones.enTransaccion(() -> {
            NovedadDeAusentismo solicitud = buscar(id);
            solicitud.aprobarConDias(diasHabiles, diasTotales);
            if (!confirmarTraslape && novedades.seSolapaConAprobada(solicitud.empleadoId(),
                    solicitud.fechaInicio(), solicitud.fechaFin())) {
                throw new ReglaDeNegocioViolada("NOVEDAD_TRASLAPADA",
                        "El empleado ya tiene una ausencia aprobada en esas fechas. "
                        + "Confirme si desea aprobar esta también.");
            }
            NovedadDeAusentismo g = novedades.guardar(solicitud);
            auditar(g, AccionAuditable.NOVEDAD_REGISTRADA, actor,
                    "El administrador aprobó la solicitud de ausentismo, con " + diasHabiles + " días hábiles y "
                    + diasTotales + " días totales");
            return g;
        });
        notificador.resuelta(guardada, actor);
        return guardada;
    }

    /** Paso 5 · rechazada, con el motivo conservado. */
    public NovedadDeAusentismo rechazar(NovedadId id, String motivo, ActorDeLaOperacion actor) {
        NovedadDeAusentismo guardada = transacciones.enTransaccion(() -> {
            NovedadDeAusentismo solicitud = buscar(id);
            solicitud.rechazar(motivo);
            NovedadDeAusentismo g = novedades.guardar(solicitud);
            auditar(g, AccionAuditable.NOVEDAD_RECHAZADA, actor, "El administrador rechazó la solicitud de "
                    + "ausentismo");
            return g;
        });
        notificador.resuelta(guardada, actor);
        return guardada;
    }

    private NovedadDeAusentismo buscar(NovedadId id) {
        NovedadDeAusentismo solicitud = novedades.porId(id).orElseThrow(
                () -> new RecursoNoEncontrado("La solicitud no existe."));
        // FE-01: una CANCELADA_POR_RETIRO no es "no encontrada", el agregado
        // mismo se niega a resolverla con un mensaje que nombra el estado
        // (aprobarConDias/rechazar exigen PENDIENTE y lanzan SOLICITUD_NO_PENDIENTE).
        return solicitud;
    }

    private void auditar(NovedadDeAusentismo solicitud, AccionAuditable accion, ActorDeLaOperacion actor,
                         String motivoDelAsiento) {
        Instantanea antes = Instantanea.de().con("estado", EstadoDeNovedad.PENDIENTE.name());
        Instantanea despues = Instantanea.de().con("estado", solicitud.estado().name());
        solicitud.diasHabiles().ifPresent(d -> despues.con("diasHabiles", d));
        solicitud.diasTotales().ifPresent(d -> despues.con("diasTotales", d));
        solicitud.motivoResolucion().ifPresent(m -> despues.con("motivo_resolucion", m));

        auditor.registrarConLaOperacion(new AsientoAuditoria(
                accion,
                ResultadoDeLaAccion.EXITOSO,
                "novedad_ausentismo",
                solicitud.id().map(NovedadId::valor).orElse(null),
                actor.cuentaId(),
                actor.rol(),
                actor.conCuentaDeRespaldo(),
                solicitud.empleadoId(),
                antes.json(),
                despues.json(),
                motivoDelAsiento,
                OrigenDelCambio.ADMINISTRADOR,
                null,
                solicitud.periodoLaboralId()));
    }
}
