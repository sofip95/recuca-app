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
}
