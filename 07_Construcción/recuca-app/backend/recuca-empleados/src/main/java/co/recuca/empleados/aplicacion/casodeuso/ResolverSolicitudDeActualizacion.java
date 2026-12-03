package co.recuca.empleados.aplicacion.casodeuso;

import co.recuca.compartido.auditoria.AccionAuditable;
import co.recuca.compartido.auditoria.AsientoAuditoria;
import co.recuca.compartido.auditoria.Auditor;
import co.recuca.compartido.auditoria.Instantanea;
import co.recuca.compartido.auditoria.OrigenDelCambio;
import co.recuca.compartido.auditoria.ResultadoDeLaAccion;
import co.recuca.compartido.dominio.GestorDeTransacciones;
import co.recuca.compartido.dominio.RecursoNoEncontrado;
import co.recuca.compartido.dominio.Reloj;
import co.recuca.empleados.aplicacion.puerto.ActorDeLaOperacion;
import co.recuca.empleados.aplicacion.puerto.NotificadorDeSolicitudes;
import co.recuca.empleados.aplicacion.puerto.SolicitudRepositorio;
import co.recuca.empleados.dominio.EstadoDeSolicitud;
import co.recuca.empleados.dominio.SolicitudDeActualizacion;
import co.recuca.empleados.dominio.SolicitudId;

import java.util.List;

/**
 * CU-013 · Aprobar o rechazar solicitud de actualización.
 *
 * <p>Trazabilidad: RF-EMP-04 · RN-02, RN-07, RN-14, RN-19.</p>
 *
 * <h2>Dos operaciones y una sola clase</h2>
 *
 * <p>Aprobar y rechazar son el mismo caso de uso —el administrador resuelve una
 * solicitud pendiente— con dos desenlaces, y comparten todo lo que hay antes de
 * decidir: buscarla, comprobar que sigue siendo resoluble y auditar. Separarlas
 * en dos clases duplicaría esas tres cosas para no compartir ninguna.</p>
 *
 * <h2>El rechazo conserva su motivo, y no se borra nada</h2>
 *
 * <p>Criterios de aceptación 2 y 3. Una solicitud rechazada queda
 * {@code RECHAZADA} con el motivo que escribió el administrador, y sigue en la
 * tabla: RN-19 no admite el borrado y el rol de la aplicación no tiene
 * privilegio de {@code DELETE} sobre ella. El empleado puede leer por qué se le
 * negó, que es lo que le permite volver a pedirlo bien.</p>
 *
 * <h2>FE-01 · el titular fue retirado mientras esperaba</h2>
 *
 * <p>El retiro cancela en bloque las solicitudes en curso (RN-14, CU-017), de
 * modo que cuando el administrador llega aquí la solicitud ya figura como
 * {@code CANCELADA_POR_RETIRO}. No se resuelve: el agregado se niega y el mensaje
 * nombra el estado, porque el administrador necesita saber <b>por qué</b> no
 * puede, y «cancelada por retiro» es una explicación completa.</p>
 */
public class ResolverSolicitudDeActualizacion {

    private final SolicitudRepositorio solicitudes;
    private final NotificadorDeSolicitudes notificador;
    private final Auditor auditor;
    private final GestorDeTransacciones transacciones;
    private final Reloj reloj;

    public ResolverSolicitudDeActualizacion(SolicitudRepositorio solicitudes,
                                            NotificadorDeSolicitudes notificador,
                                            Auditor auditor,
                                            GestorDeTransacciones transacciones,
                                            Reloj reloj) {
        this.solicitudes = solicitudes;
        this.notificador = notificador;
        this.auditor = auditor;
        this.transacciones = transacciones;
        this.reloj = reloj;
    }

    /** Paso 1 · la bandeja de lo que espera decisión. */
    public List<SolicitudDeActualizacion> pendientes() {
        return solicitudes.pendientesDeAprobacion();
    }

    /** Paso 1 · la solicitud concreta, con sus campos y su motivo. */
    public SolicitudDeActualizacion consultar(SolicitudId id) {
        return buscar(id);
    }

    /** Paso 3 · aprobada, la solicitud pasa a vigente y habilita al empleado. */
    public SolicitudDeActualizacion aprobar(SolicitudId id, ActorDeLaOperacion actor) {
        return transacciones.enTransaccion(() -> {
            SolicitudDeActualizacion solicitud = buscar(id);
            solicitud.aprobar(reloj.ahora());
            SolicitudDeActualizacion guardada = solicitudes.guardar(solicitud);
            auditar(guardada, AccionAuditable.SOLICITUD_APROBADA, actor,
                    "El administrador aprobó la solicitud; el empleado queda habilitado sobre "
                    + guardada.campos().size()
                    + (guardada.campos().size() == 1 ? " campo" : " campos") + " (CU-013)");
            notificador.resuelta(guardada, actor);
            return guardada;
        });
    }

    /** Paso 4 · rechazada, con el motivo conservado. */
    public SolicitudDeActualizacion rechazar(SolicitudId id, String motivo, ActorDeLaOperacion actor) {
        return transacciones.enTransaccion(() -> {
            SolicitudDeActualizacion solicitud = buscar(id);
            solicitud.rechazar(motivo, reloj.ahora());
            SolicitudDeActualizacion guardada = solicitudes.guardar(solicitud);
            auditar(guardada, AccionAuditable.SOLICITUD_RECHAZADA, actor,
                    "El administrador rechazó la solicitud (CU-013)");
            notificador.resuelta(guardada, actor);
            return guardada;
        });
    }

    private SolicitudDeActualizacion buscar(SolicitudId id) {
        return solicitudes.porId(id).orElseThrow(
                () -> new RecursoNoEncontrado("La solicitud no existe."));
    }

    /**
     * El asiento lleva el estado anterior y el nuevo.
     *
     * <p>Los dos, y no solo el nuevo: la pregunta que CU-015 tiene que poder
     * responder es «qué cambió», y un asiento que dijera únicamente
     * {@code RECHAZADA} no distinguiría el rechazo de una solicitud pendiente del
     * rechazo de una que nunca lo estuvo —que no puede ocurrir, pero eso lo sabe
     * quien conoce el código, no quien lee la bitácora tres años después—.</p>
     */
    private void auditar(SolicitudDeActualizacion solicitud,
                         AccionAuditable accion,
                         ActorDeLaOperacion actor,
                         String motivoDelAsiento) {
        Instantanea antes = Instantanea.de()
                .con("estado", EstadoDeSolicitud.PENDIENTE_DE_APROBACION.name());
        Instantanea despues = Instantanea.de()
                .con("estado", solicitud.estado().name())
                .con("campos", String.join(", ", solicitud.campos()));
        solicitud.motivoResolucion().ifPresent(m -> despues.con("motivo_resolucion", m));

        auditor.registrarConLaOperacion(new AsientoAuditoria(
                accion,
                ResultadoDeLaAccion.EXITOSO,
                "solicitud_habilitacion",
                solicitud.id().orElseThrow().valor(),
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
