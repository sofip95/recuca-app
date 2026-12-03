package co.recuca.compartido.evento;

import co.recuca.compartido.dominio.ArchivoAlmacenado;

import java.time.Instant;
import java.util.Objects;

/**
 * DEC-206 · Recuca guardó su propia copia del PDF firmado de una solicitud de
 * firma (M15). Se publica en una vuelta del sondeo posterior o igual a la de
 * {@link SolicitudDeFirmaResuelta}: la descarga del firmado puede fallar y
 * reintentarse sin que eso retrase el registro de la firma.
 *
 * <p><b>Quién lo escucha.</b> {@code ReaccionesAlEstadoDeFirma}: si el
 * documento es del catálogo ({@code DOCUMENTO_EMPLEADO}), la copia firmada
 * queda como versión nueva del documento en la ficha (M03).</p>
 *
 * <p>{@code hashDelOriginal} es la huella del archivo que se envió a firma
 * ({@code null} en solicitudes previas a V17): el suscriptor la compara con la
 * versión vigente del documento para no apilar el firmado sobre un archivo
 * distinto que alguien haya cargado mientras la firma estaba en curso.</p>
 */
public record CopiaFirmadaGuardada(long solicitudFirmaId,
                                   String documentoTipo,
                                   long documentoId,
                                   String hashDelOriginal,
                                   ArchivoAlmacenado copiaFirmada,
                                   Instant ocurridoEn) implements EventoDeDominio {

    public CopiaFirmadaGuardada {
        if (solicitudFirmaId <= 0) {
            throw new IllegalArgumentException("El identificador de la solicitud debe ser positivo");
        }
        Objects.requireNonNull(documentoTipo, "El tipo de documento es obligatorio");
        Objects.requireNonNull(copiaFirmada, "La copia firmada es obligatoria");
        Objects.requireNonNull(ocurridoEn, "El instante del hecho es obligatorio");
    }
}
