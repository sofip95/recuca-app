package co.recuca.firma.dominio;

/** Estado de un {@link Firmante} dentro de una solicitud. Literales exactos de {@code ck_firmante_estado}. */
public enum EstadoIndividualDeFirma {

    /** Notificado, a la espera de que firme o rechace. */
    PENDIENTE,

    /** Firmó; su evidencia queda asociada (CU-123 paso 6, RF-FIR-02). */
    FIRMADO,

    /** Rechazó, con motivo (CU-123 FA-01). */
    RECHAZADO,

    /** Cancelado como efecto del retiro de otro firmante o del propio (RN-14). */
    CANCELADO
}
