package co.recuca.asistencia.dominio;

/**
 * Estado de una fila de {@code asistencia.mapeo_identidad} (CU-058).
 *
 * <p>{@link #REASIGNADO} no es un borrado: cuando el dispositivo reutiliza un
 * identificador para otra persona, la fila anterior se conserva con este
 * estado en lugar de eliminarse, porque las marcaciones ya incorporadas
 * siguen apuntando al empleado que tenían y reasignar hacia atrás falsearía
 * el histórico (CU-058 FA-02).</p>
 */
public enum EstadoDeMapeo {
    ACTIVO,
    REASIGNADO
}
