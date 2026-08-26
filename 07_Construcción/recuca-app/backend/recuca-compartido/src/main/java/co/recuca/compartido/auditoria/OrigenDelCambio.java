package co.recuca.compartido.auditoria;

/**
 * Quién originó el cambio (columna {@code origen_cambio}).
 *
 * <p>Responde «quién», no «qué operación»: la operación ya la dice
 * {@link AccionAuditable}. La distinción importa por RN-02 y RF-EMP-05, que
 * exigen poder separar los cambios que hizo el administrador de los que hizo el
 * empleado amparado en una solicitud aprobada.</p>
 *
 * <p>Es un enum y no una cadena libre porque la base lo restringe con
 * {@code ck_auditoria_origen} a estos tres valores exactos. Con cadenas sueltas,
 * escribir «AUTENTICACION» compila sin problema y falla al guardar, en tiempo de
 * ejecución y solo si esa rama se ejecuta.</p>
 */
public enum OrigenDelCambio {

    /** Lo ejecutó el administrador. */
    ADMINISTRADOR,

    /** Lo ejecutó el empleado sobre sus propios datos, habilitado por una solicitud (RN-02). */
    EMPLEADO_BAJO_SOLICITUD,

    /** Lo ejecutó el sistema: proceso programado, evento de dominio o autenticación. */
    SISTEMA
}
