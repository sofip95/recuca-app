package co.recuca.documental.aplicacion.puerto;

import co.recuca.documental.dominio.SolicitudDeCargaDeDocumento;

/**
 * Avisos del ciclo de solicitudes de carga de M03 hacia el administrador y el
 * empleado (CU-119, M14; RF-DOC-04, RF-NOT-03). Mismo mecanismo que {@code
 * NotificadorDeSolicitudes} de M02 — «el mismo mecanismo aplicado a objetos
 * distintos» — duplicado a propósito por la frontera entre contextos
 * (Arquitectura.md §3).
 */
public interface NotificadorDeSolicitudesDeCarga {

    /** CU-022 paso 5 · el administrador habilitó un tipo de documento: se notifica al empleado. */
    void habilitacionConcedida(SolicitudDeCargaDeDocumento solicitud, ActorDeLaOperacion actor);

    /** CU-024 · el empleado pidió aprobación: se notifica al administrador. */
    void pendienteDeAprobacion(SolicitudDeCargaDeDocumento solicitud, ActorDeLaOperacion actor);

    /** CU-025 · resuelta (aprobada o rechazada): se notifica al empleado. */
    void resuelta(SolicitudDeCargaDeDocumento solicitud, ActorDeLaOperacion actor);

    /**
     * Ampliación de CU-025/CU-030 · la solicitud sigue vigente hace más de 8
     * días calendario sin que el empleado cargue el documento: se le
     * recuerda (a pedido directo de Sofía).
     */
    void recordatorioDePendiente(SolicitudDeCargaDeDocumento solicitud);
}
