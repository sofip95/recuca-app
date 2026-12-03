package co.recuca.compartido.evento;

import java.time.Instant;
import java.util.Objects;

/**
 * Se envió un documento a firma y el proveedor lo recibió (CU-122). DEC-200.
 *
 * <p>Pareja de {@link SolicitudDeFirmaResuelta}: con las dos, el módulo dueño
 * del documento (M04 para un contrato, M03 para un documento de la ficha)
 * mantiene su propio reflejo de en qué va la firma, sin depender de M15.
 * No se publica cuando el envío falla ({@code FALLIDA}): el documento no
 * quedó en circulación.</p>
 *
 * <p>Síncrono, dentro de la transacción que guarda la solicitud (mismo
 * mecanismo que {@link EmpleadoRetirado}).</p>
 */
public record SolicitudDeFirmaEnviada(long solicitudFirmaId,
                                      String documentoTipo,
                                      long documentoId,
                                      Instant ocurridoEn) implements EventoDeDominio {

    public SolicitudDeFirmaEnviada {
        if (solicitudFirmaId <= 0) {
            throw new IllegalArgumentException("El identificador de la solicitud debe ser positivo");
        }
        Objects.requireNonNull(documentoTipo, "El tipo de documento es obligatorio");
        if (documentoId <= 0) {
            throw new IllegalArgumentException("El identificador del documento debe ser positivo");
        }
        Objects.requireNonNull(ocurridoEn, "El instante del hecho es obligatorio");
    }
}
