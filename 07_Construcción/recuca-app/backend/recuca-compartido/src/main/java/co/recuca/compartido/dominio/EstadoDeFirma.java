package co.recuca.compartido.dominio;

/**
 * En qué va la firma digital (M15) de un documento que pertenece a otro
 * módulo: un contrato (M04) o un documento de la ficha (M03). DEC-200.
 *
 * <p>Vive en el núcleo compartido porque lo usan dos módulos que no se
 * conocen entre sí, y ninguno de ellos puede depender de {@code recuca-firma}
 * (Arquitectura.md §3: firma depende de contratos y documental, no al revés).
 * Es un reflejo, no la fuente: la solicitud de firma y su evidencia siguen
 * viviendo en {@code firma.solicitud_firma}. El valor lo mantienen los
 * suscriptores de {@code SolicitudDeFirmaEnviada} y
 * {@code SolicitudDeFirmaResuelta}.</p>
 *
 * <p>Nulo en el agregado significa «nunca se envió a firma».</p>
 */
public enum EstadoDeFirma {
    /** Hay una solicitud de firma en curso. */
    PENDIENTE,
    /** Todos los firmantes firmaron. */
    FIRMADO,
    /** Un firmante rechazó; el agregado guarda el motivo. */
    RECHAZADO,
    /** La solicitud se canceló porque el firmante se retiró (RN-14). */
    CANCELADA;

    /**
     * Traduce el estado final que publica M15 ({@code FIRMADO}, {@code
     * RECHAZADO}, {@code CANCELADA_POR_RETIRO}).
     *
     * @throws IllegalArgumentException si no es un estado final conocido.
     */
    public static EstadoDeFirma desdeEstadoFinal(String estadoFinal) {
        return switch (estadoFinal) {
            case "FIRMADO" -> FIRMADO;
            case "RECHAZADO" -> RECHAZADO;
            case "CANCELADA_POR_RETIRO" -> CANCELADA;
            default -> throw new IllegalArgumentException("Estado final de firma desconocido: " + estadoFinal);
        };
    }
}
