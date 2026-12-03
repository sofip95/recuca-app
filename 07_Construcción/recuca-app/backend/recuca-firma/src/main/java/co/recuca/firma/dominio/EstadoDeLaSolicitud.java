package co.recuca.firma.dominio;

/**
 * Estado de una {@link SolicitudDeFirma} (CU-122/123). Los cinco literales
 * exactos de {@code ck_solicitud_firma_estado}
 * (V7__contextos_biblioteca_matrices_firma.sql): un sexto valor aquí compila
 * y falla al guardar, en tiempo de ejecución.
 */
public enum EstadoDeLaSolicitud {

    /** En circulación, a la espera de que firmen los que faltan (CU-122 paso 6). */
    PENDIENTE_DE_FIRMA,

    /** Todos los firmantes firmaron (CU-123 criterio 4). */
    FIRMADO,

    /** Al menos un firmante rechazó; el motivo se conserva (CU-123 FA-01, RN-19). */
    RECHAZADO,

    /** Cancelada como efecto del retiro de un firmante; no bloquea el retiro (RN-14). */
    CANCELADA_POR_RETIRO,

    /** El proveedor no recibió el documento; nunca estuvo pendiente de firma (CU-122 FE-03). */
    FALLIDA
}
