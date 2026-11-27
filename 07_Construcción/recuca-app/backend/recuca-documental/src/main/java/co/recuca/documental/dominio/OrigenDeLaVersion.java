package co.recuca.documental.dominio;

/**
 * Quién cargó una versión del documento (CU-021, CU-023).
 *
 * <p>La auditoría debe distinguirlas (CU-023 criterio de aceptación 3): la
 * columna {@code version_documento.origen} es justamente lo que hace posible
 * esa distinción sin tener que inferirla de otro dato.</p>
 */
public enum OrigenDeLaVersion {
    ADMINISTRADOR,
    EMPLEADO_BAJO_SOLICITUD,
    /** DEC-206 · la copia firmada que M15 guarda al completarse la firma; sin {@code cargadoPor}. */
    FIRMA_DIGITAL
}
