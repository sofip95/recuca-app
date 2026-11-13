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
 * <p><b>Quién lo escucha (DEC-200).</b> {@code ReaccionesAlEstadoDeFirma}, en
 * {@code recuca-arranque}: según {@code documentoTipo}, actualiza el reflejo
 * de la firma en el contrato (M04, {@code contratos.contrato.estado_firma} y
 * {@code pendiente_de_firma}) o en el documento de la ficha (M03, {@code
 * documental.documento_empleado.estado_firma}). Hasta el 13 nov 2026 no lo
 * escuchaba nadie, y un documento rechazado seguía apareciendo como vigente
 * sin ninguna marca (DEC-199).</p>
 *
 * <p>{@code documentoTipo}/{@code documentoId} son la misma referencia
 * polimórfica de {@code firma.solicitud_firma}: un evento no lleva el agregado
 * completo, solo lo que un suscriptor necesita para decidir si le interesa.
 * {@code motivoRechazo} solo viene cuando {@code estadoFinal} es
 * {@code RECHAZADO}.</p>
 */
public record SolicitudDeFirmaResuelta(long solicitudFirmaId,
                                       String documentoTipo,
                                       long documentoId,
                                       String estadoFinal,
                                       String motivoRechazo,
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
