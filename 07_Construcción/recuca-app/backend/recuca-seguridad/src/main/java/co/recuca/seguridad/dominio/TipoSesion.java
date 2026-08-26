package co.recuca.seguridad.dominio;

/**
 * PLENA da acceso a todo lo que el rol permita. RESTRINGIDA solo admite el
 * cambio de contraseña (RN-20, CU-001 FA-01): mientras el cambio obligatorio
 * esté pendiente, el servidor rechaza cualquier otra petición.
 */
public enum TipoSesion { PLENA, RESTRINGIDA }
