package co.recuca.documental.aplicacion.casodeuso;

import co.recuca.compartido.auditoria.AccionAuditable;
import co.recuca.compartido.auditoria.AsientoAuditoria;
import co.recuca.compartido.auditoria.Auditor;
import co.recuca.compartido.auditoria.Instantanea;
import co.recuca.compartido.auditoria.OrigenDelCambio;
import co.recuca.compartido.auditoria.ResultadoDeLaAccion;
import co.recuca.compartido.dominio.GestorDeTransacciones;
import co.recuca.compartido.dominio.RecursoNoEncontrado;
import co.recuca.compartido.dominio.Reloj;
import co.recuca.documental.aplicacion.puerto.ActorDeLaOperacion;
import co.recuca.documental.aplicacion.puerto.NotificadorDeSolicitudesDeCarga;
import co.recuca.documental.aplicacion.puerto.SolicitudDeCargaRepositorio;
import co.recuca.documental.dominio.EstadoDeSolicitud;
import co.recuca.documental.dominio.SolicitudDeCargaDeDocumento;
import co.recuca.documental.dominio.SolicitudDeCargaId;
import co.recuca.documental.dominio.TipoDocumentoId;

import java.util.List;

/**
 * CU-025 · Aprobar o rechazar solicitud de carga.
 *
 * <p>Trazabilidad: RF-DOC-04 · RN-05, RN-07, RN-14, RN-19.</p>
 *
 * <p>Aprobar y rechazar comparten todo lo que hay antes de decidir: buscarla,
 * comprobar que sigue siendo resoluble y auditar (mismo motivo que {@code
 * ResolverSolicitudDeActualizacion} en M02 los une en una clase).</p>
 *
 * <h2>FE-01 · el empleado fue retirado mientras esperaba</h2>
 *
 * <p>El retiro cancela en bloque las solicitudes en curso (RN-14). Cuando el
 * administrador llega aquí la solicitud ya figura {@code
 * CANCELADA_POR_RETIRO}; el agregado se niega a resolverla y el mensaje nombra
 * el estado.</p>
 */
public class ResolverSolicitudDeCarga {

    private final SolicitudDeCargaRepositorio solicitudes;
    private final NotificadorDeSolicitudesDeCarga notificador;
    private final Auditor auditor;
    private final GestorDeTransacciones transacciones;
    private final Reloj reloj;

    public ResolverSolicitudDeCarga(SolicitudDeCargaRepositorio solicitudes, NotificadorDeSolicitudesDeCarga notificador,
                                    Auditor auditor, GestorDeTransacciones transacciones, Reloj reloj) {
        this.solicitudes = solicitudes;
        this.notificador = notificador;
        this.auditor = auditor;
        this.transacciones = transacciones;
        this.reloj = reloj;
    }

    /** Paso 1 · la bandeja de lo que espera decisión. */
    public List<SolicitudDeCargaDeDocumento> pendientes() {
        return solicitudes.pendientesDeAprobacion();
    }

    public SolicitudDeCargaDeDocumento consultar(SolicitudDeCargaId id) {
        return buscar(id);
    }

    /** Paso 3 · aprobada, la solicitud pasa a vigente y habilita la carga (CU-023). */
    public SolicitudDeCargaDeDocumento aprobar(SolicitudDeCargaId id, ActorDeLaOperacion actor) {
        return transacciones.enTransaccion(() -> {
            SolicitudDeCargaDeDocumento solicitud = buscar(id);
            solicitud.aprobar(reloj.ahora());
            SolicitudDeCargaDeDocumento guardada = solicitudes.guardar(solicitud);
            auditar(guardada, AccionAuditable.SOLICITUD_APROBADA, actor,
                    "El administrador aprobó la solicitud; el empleado queda habilitado a cargar el documento (CU-025)");
            notificador.resuelta(guardada, actor);
            return guardada;
        });
    }

    /** Paso 4 · rechazada, con el motivo conservado. */
    public SolicitudDeCargaDeDocumento rechazar(SolicitudDeCargaId id, String motivo, ActorDeLaOperacion actor) {
        return transacciones.enTransaccion(() -> {
            SolicitudDeCargaDeDocumento solicitud = buscar(id);
            solicitud.rechazar(motivo, reloj.ahora());
            SolicitudDeCargaDeDocumento guardada = solicitudes.guardar(solicitud);
            auditar(guardada, AccionAuditable.SOLICITUD_RECHAZADA, actor, "El administrador rechazó la solicitud (CU-025)");
            notificador.resuelta(guardada, actor);
            return guardada;
        });
    }

    private SolicitudDeCargaDeDocumento buscar(SolicitudDeCargaId id) {
        return solicitudes.porId(id).orElseThrow(() -> new RecursoNoEncontrado("La solicitud no existe."));
    }

    private void auditar(SolicitudDeCargaDeDocumento solicitud, AccionAuditable accion, ActorDeLaOperacion actor,
                         String motivoDelAsiento) {
        Instantanea antes = Instantanea.de().con("estado", EstadoDeSolicitud.PENDIENTE_DE_APROBACION.name());
        Instantanea despues = Instantanea.de()
                .con("estado", solicitud.estado().name())
                .con("tipoDocumentoId", solicitud.tipoDocumentoId().map(TipoDocumentoId::valor).orElse(null))
                .con("nombreDocumento", solicitud.nombreDocumento().orElse(null));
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
