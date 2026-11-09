package co.recuca.empleados.aplicacion.puerto;

import co.recuca.empleados.dominio.SolicitudDeActualizacion;

/**
 * Avisos del ciclo de solicitudes de M02 hacia el administrador y el empleado
 * (CU-119, M14; RF-EMP-04, RF-NOT-03).
 *
 * <p>Implementado en {@code recuca-arranque} contra {@code
 * GenerarNotificacionPorEvento} (DEC-164): mientras M14 no existía, CU-011
 * y CU-022 lo dejaban anotado como «lo que este caso de uso todavía no hace»
 * (mismo criterio de DEC-156 aplicado sin un adaptador de solo registro,
 * porque en esta tanda M14 ya existía cuando se escribieron).</p>
 */
public interface NotificadorDeSolicitudes {

    /** CU-011 paso 5 · el administrador habilitó campos: se notifica al empleado. */
    void habilitacionConcedida(SolicitudDeActualizacion solicitud, ActorDeLaOperacion actor);

    /** CU-012 · el empleado pidió aprobación: se notifica al administrador. */
    void pendienteDeAprobacion(SolicitudDeActualizacion solicitud, ActorDeLaOperacion actor);

    /** CU-013 · resuelta (aprobada o rechazada): se notifica al empleado. */
    void resuelta(SolicitudDeActualizacion solicitud, ActorDeLaOperacion actor);

    /**
     * Ampliación de CU-013/CU-030 · la solicitud sigue vigente hace más de 8
     * días calendario sin que el empleado actualice el dato: se le recuerda
     * (a pedido directo de Sofía).
     */
    void recordatorioDePendiente(SolicitudDeActualizacion solicitud);
}
