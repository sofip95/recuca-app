package co.recuca.asistencia.aplicacion.puerto;

/**
 * CU-057 FE-02 · «a diferencia de una caída puntual, un fallo de
 * credenciales no se resuelve solo y requiere intervención».
 *
 * <p>El adaptador de este ciclo es de solo registro (mismo patrón que
 * {@code NotificadorPorRegistro} de M01, DEC-156): conectarlo a la bandeja
 * real de M14 exige ampliar {@code notificaciones.notificacion_tipo}
 * (migración) y no era necesario para dejar M07 operable con la cuenta real
 * de Sofía. Documentado a propósito, no una omisión.</p>
 */
public interface NotificadorDeAsistencia {

    void fallaDeAutenticacion(String detalle);

    /**
     * CU-057 · la tarea programada no pudo correr porque nunca hubo una
     * primera sincronización manual exitosa (sin marca de la que partir): a
     * diferencia de una caída puntual, esto se repite en cada disparo
     * siguiente hasta que alguien corra la escotilla manual (FA-01), así que
     * merece la misma visibilidad que un fallo de autenticación (hallazgo de
     * revisión: antes solo quedaba en el log de la tarea, a nivel WARN).
     */
    void sinSincronizacionPrevia(String detalle);
}
