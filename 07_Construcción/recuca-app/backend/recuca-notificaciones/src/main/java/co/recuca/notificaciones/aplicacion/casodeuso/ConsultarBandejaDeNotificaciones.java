package co.recuca.notificaciones.aplicacion.casodeuso;

import co.recuca.compartido.dominio.CuentaAccesoId;
import co.recuca.compartido.dominio.Reloj;
import co.recuca.compartido.dominio.RecursoNoEncontrado;
import co.recuca.notificaciones.aplicacion.puerto.NotificacionRepositorio;
import co.recuca.notificaciones.dominio.EstadoDeNotificacion;
import co.recuca.notificaciones.dominio.Notificacion;
import co.recuca.notificaciones.dominio.NotificacionId;
import co.recuca.notificaciones.dominio.TipoDeNotificacion;

import java.util.List;

/**
 * CU-120 · Consultar bandeja de notificaciones.
 *
 * <p>Trazabilidad: RF-NOT-06, RN-09 (cada usuario ve solo las suyas), RN-19
 * (nunca se eliminan).</p>
 *
 * <h2>Alcance de la visibilidad (RN-09), igual que CU-010</h2>
 *
 * <p>{@link #bandeja} y {@link #contarNoLeidas} no reciben un identificador
 * de destinatario que un cliente pudiera manipular: reciben el de la sesión
 * de quien pregunta. {@link #abrir} y {@link #marcarVariasComoLeidas} sí
 * reciben identificadores de notificación —son recursos direccionables por
 * id, a diferencia de «mi bandeja»— y por eso verifican la pertenencia en el
 * servidor antes de tocar nada: el criterio de aceptación 2 de CU-120
 * («una petición manipulada hacia la bandeja de otro usuario es rechazada en
 * el servidor») se cumple ahí.</p>
 *
 * <h2>Sin auditoría, igual que la ficha (DEC-073)</h2>
 *
 * <p>El Anexo H no tiene un literal para «notificación consultada» ni para
 * «notificación marcada como leída», y no se inventa: leer y marcar como
 * leída no son las acciones críticas que RN-07 exige auditar —igual que
 * {@code ConsultarFichaDeEmpleado} no audita abrir una ficha—. Lo que CU-119
 * sí audita es la emisión, no la lectura.</p>
 */
public class ConsultarBandejaDeNotificaciones {

    private final NotificacionRepositorio notificaciones;
    private final Reloj reloj;

    public ConsultarBandejaDeNotificaciones(NotificacionRepositorio notificaciones, Reloj reloj) {
        this.notificaciones = notificaciones;
        this.reloj = reloj;
    }

    /** CU-120 pasos 1 y 2, FA-01 (filtrar por tipo o por estado). */
    public List<Notificacion> bandeja(CuentaAccesoId cuentaDeLaSesion, TipoDeNotificacion tipo,
                                      EstadoDeNotificacion estado) {
        return notificaciones.bandejaDe(cuentaDeLaSesion, tipo, estado);
    }

    /** CU-120 FA-03 · el indicador de pendientes visible en todas las pantallas. */
    public long contarNoLeidas(CuentaAccesoId cuentaDeLaSesion) {
        return notificaciones.contarNoLeidas(cuentaDeLaSesion);
    }

    /** CU-120 pasos 3 y 4 · abrir una notificación la marca como leída. */
    public Notificacion abrir(NotificacionId id, CuentaAccesoId cuentaDeLaSesion) {
        Notificacion notificacion = exigirPropia(id, cuentaDeLaSesion);
        notificacion.marcarComoLeida(reloj.ahora());
        notificaciones.guardar(notificacion);
        return notificacion;
    }

    /** CU-120 FA-02 · marcar varias como leídas sin abrirlas una a una. */
    public int marcarVariasComoLeidas(List<NotificacionId> ids, CuentaAccesoId cuentaDeLaSesion) {
        return notificaciones.marcarVariasComoLeidas(ids, cuentaDeLaSesion, reloj.ahora());
    }

    private Notificacion exigirPropia(NotificacionId id, CuentaAccesoId cuentaDeLaSesion) {
        Notificacion notificacion = notificaciones.porId(id).orElseThrow(
                () -> new RecursoNoEncontrado("La notificación no existe."));
        // RN-09, criterio de aceptación 2: un 404 y no un 403, para no revelar
        // siquiera que el id pertenece a la notificación de otra persona.
        if (!notificacion.destinatarioCuentaId().equals(cuentaDeLaSesion)) {
            throw new RecursoNoEncontrado("La notificación no existe.");
        }
        return notificacion;
    }
}
