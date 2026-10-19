package co.recuca.compartido.evento;

import java.time.Instant;
import java.util.Objects;

/**
 * Una solicitud de firma (M15) dejó de estar pendiente: quedó {@code FIRMADO},
 * {@code RECHAZADO} o {@code CANCELADA_POR_RETIRO} (CU-123, RN-14).
 *
 * <p>Vive en el núcleo compartido y no en {@code recuca-firma}, mismo motivo
 * que {@link EmpleadoRetirado}: si un módulo quiere suscribirse sin depender
 * de M15 en compilación, el evento no puede vivir en el módulo que lo
 * publica.</p>
 *
 * <p><b>Para qué sirve hoy: para nadie todavía.</b> {@code
 * contratos.contrato.pendiente_de_firma} (columna dormida desde
 * V5__contextos_contratos_y_novedades.sql) está pensada exactamente para que
 * un suscriptor de este evento la mantenga — "la mantiene el suscriptor del
 * evento de firma", dice su comentario— pero ese suscriptor no existe:
 * depende de CU-034/035/036 (M04), fuera de alcance por DEC-097. Este evento
 * se publica desde ya para que M15 no necesite cambiar el día en que ese
 * suscriptor se construya.</p>
 *
 * <p>{@code documentoTipo}/{@code documentoId} son la misma referencia
 * polimórfica de {@code firma.solicitud_firma}: un evento no lleva el agregado
 * completo, solo lo que un suscriptor necesita para decidir si le interesa.</p>
 */
public record SolicitudDeFirmaResuelta(long solicitudFirmaId,
                                       String documentoTipo,
                                       long documentoId,
                                       String estadoFinal,
                                       Instant ocurridoEn) implements EventoDeDominio {

    public SolicitudDeFirmaResuelta {
        if (solicitudFirmaId <= 0) {
            throw new IllegalArgumentException("El identificador de la solicitud debe ser positivo");
        }
        Objects.requireNonNull(documentoTipo, "El tipo de documento es obligatorio");
        if (documentoId <= 0) {
            throw new IllegalArgumentException("El identificador del documento debe ser positivo");
        }
        Objects.requireNonNull(estadoFinal, "El estado final es obligatorio");
        Objects.requireNonNull(ocurridoEn, "El instante del hecho es obligatorio");
    }
}
