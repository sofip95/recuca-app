package co.recuca.seguridad.dominio;

import java.util.List;

/**
 * Matriz de permisos por rol (CU-006, §5.3 del documento de requisitos).
 *
 * <p><b>CU-006 es de consulta, no de configuración</b>, y por eso esto es una
 * constante del código y no una tabla. El sistema tiene dos roles fijos
 * definidos en RF-USR-02 y RF-USR-03; ningún requisito contempla crear roles ni
 * redefinir permisos. Modelarlo como administración editable introduciría un
 * mecanismo de permisos dinámicos que ningún requisito respalda y que
 * multiplicaría la superficie de riesgo del control de acceso.</p>
 *
 * <p>Dicho de otro modo: si algún día hace falta un tercer rol, que exija
 * cambiar el código y pasar por una decisión documentada es una garantía, no un
 * inconveniente.</p>
 */
public final class MatrizDePermisos {

    public record Permiso(String area, boolean administrador, boolean empleado, String matiz) {}

    private static final List<Permiso> PERMISOS = List.of(
        new Permiso("Empleados · ficha completa",        true,  false, "El empleado solo ve la suya (CU-010)"),
        new Permiso("Empleados · edición",               true,  false, "El empleado edita solo bajo solicitud aprobada (RN-02)"),
        new Permiso("Documentos propios",                true,  true,  "El empleado consulta los suyos y carga bajo solicitud (RN-05)"),
        new Permiso("Documentos de terceros",            true,  false, null),
        new Permiso("Contratos",                         true,  false, null),
        new Permiso("Novedades · solicitar",             true,  true,  null),
        new Permiso("Novedades · aprobar",               true,  false, null),
        new Permiso("Historial de asistencia",           true,  false, "Vedado al empleado incluso sobre sí mismo (RN-09)"),
        new Permiso("Saldo de vacaciones",               true,  false, "Vedado al empleado (RN-09)"),
        new Permiso("Evaluaciones médicas",              true,  false, "Dato sensible, Ley 1581 art. 5"),
        new Permiso("Bibliotecas documentales",          true,  false, "Exclusivo del administrador (DEC-039)"),
        new Permiso("Matrices y hoja de cálculo",        true,  false, null),
        new Permiso("Reportes",                          true,  false, null),
        new Permiso("Bitácora de auditoría",             true,  false, "Solo lectura, también para el administrador (CU-005)"),
        new Permiso("Cuentas de acceso",                 true,  false, null),
        new Permiso("Capacitaciones · consultar",        true,  true,  null),
        new Permiso("Capacitaciones · administrar",      true,  false, null),
        new Permiso("Firma digital · firmar",            true,  true,  "Cada quien firma lo suyo"),
        new Permiso("Firma digital · enviar a firma",    true,  false, null));

    private MatrizDePermisos() { }

    public static List<Permiso> permisos() {
        return PERMISOS;
    }
}
