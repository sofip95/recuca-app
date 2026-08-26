package co.recuca.seguridad.dominio;

/**
 * Rol del sistema (RF-USR-03). Enumeración cerrada y no tabla: ningún requisito
 * contempla crear roles, y CU-006 es de consulta. Coincide con la restricción
 * {@code ck_cuenta_rol} de la base.
 */
public enum Rol { ADMINISTRADOR, EMPLEADO }
