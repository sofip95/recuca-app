package co.recuca.novedades.aplicacion.puerto;

import co.recuca.novedades.dominio.NovedadDeAusentismo;

/**
 * Avisos del ciclo de solicitudes de ausentismo hacia el administrador y el
 * empleado (CU-119, M14; RF-NOT-03). Mismo mecanismo que {@code
 * NotificadorDeSolicitudes} (M02) y {@code NotificadorDeSolicitudesDeCarga}
 * (M03), DEC-164.
 */
public interface NotificadorDeAusentismo {

    /** CU-039 paso 6 · el empleado radicó, se notifica al administrador. */
    void pendienteDeAprobacion(NovedadDeAusentismo solicitud, ActorDeLaOperacion actor);

    /** CU-041 paso 6 · resuelta (aprobada o rechazada), se notifica al empleado. */
    void resuelta(NovedadDeAusentismo solicitud, ActorDeLaOperacion actor);
}
