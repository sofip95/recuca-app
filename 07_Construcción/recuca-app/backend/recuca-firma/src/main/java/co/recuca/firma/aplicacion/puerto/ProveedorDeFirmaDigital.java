package co.recuca.firma.aplicacion.puerto;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

/**
 * El proveedor externo de firma digital, detrás de un puerto (nota de
 * arquitectura de M15): el dominio conoce el concepto de solicitud de firma y
 * de evidencia, no a OpenSign ni a ningún otro proveedor concreto. Cambiar de
 * proveedor afecta solo al adaptador que implementa esta interfaz.
 */
public interface ProveedorDeFirmaDigital {

    /**
     * Envía el documento a firma (CU-122 paso 5) y devuelve la referencia que
     * el proveedor le asignó (INV-FIR-06): es lo que permite, más adelante,
     * verificar su estado antes de dar una firma por fallida.
     *
     * @param ordenSecuencial si es {@code true}, el proveedor debe notificar y exigir la firma
     *        de cada firmante en el orden de la lista, uno a la vez, en vez de a todos al mismo
     *        tiempo.
     * @throws FalloDelProveedor si el proveedor no pudo recibir el documento
     *                           (CU-122 FE-03) — ninguna solicitud debe
     *                           quedar marcada como pendiente de firma en ese
     *                           caso.
     */
    String enviarAFirma(DocumentoAFirmar documento, List<DatosDelFirmante> firmantes, boolean ordenSecuencial);

    /** Consulta el estado actual (CU-123, disparado por el sondeo programado). */
    EstadoExternoDeSolicitud consultarEstado(String referenciaProveedor);

    /**
     * Anula la solicitud en el proveedor (RN-14, retiro del firmante): sin esto, cancelar la
     * solicitud solo en Recuca deja el enlace de firma vivo en el proveedor indefinidamente.
     * Quien la invoca no debe dejar que un fallo aquí bloquee ni revierta la cancelación local
     * (Arquitectura.md §4, "sin precondiciones bloqueantes") ni el retiro del empleado (CU-017).
     */
    void cancelar(String referenciaProveedor);

    /**
     * DEC-206 · el PDF firmado, tal como el proveedor lo entrega cuando la solicitud
     * está completa, para que Recuca guarde su propia copia. {@code empty} si el
     * proveedor todavía no lo tiene completo o no lo pudo entregar en este momento
     * (el sondeo lo reintenta en la vuelta siguiente).
     */
    Optional<byte[]> descargarDocumentoFirmado(String referenciaProveedor);

    /**
     * @param nombreParaMostrar el nombre que el firmante ve en el correo y en el
     *                          proveedor (DEC-209): el que se le dio en Recuca, o el
     *                          del archivo si no se le dio ninguno.
     */
    record DocumentoAFirmar(byte[] contenido, String nombreArchivo, String nombreParaMostrar) {
        public DocumentoAFirmar {
            if (nombreParaMostrar == null || nombreParaMostrar.isBlank()) {
                nombreParaMostrar = nombreArchivo;
            }
        }

        public DocumentoAFirmar(byte[] contenido, String nombreArchivo) {
            this(contenido, nombreArchivo, null);
        }
    }

    record DatosDelFirmante(String nombre, String correo) {}

    record EstadoExternoDeSolicitud(boolean completado, String urlDocumentoFirmado,
                                    List<EvidenciaExterna> evidenciaPorFirmante) {}

    /**
     * Lo que el proveedor reporta de un firmante. Se correlaciona con el
     * {@link co.recuca.firma.dominio.Firmante} de Recuca por correo, porque
     * es el único dato que ambos lados comparten con seguridad.
     *
     * <p>{@code huellaDocumento}: SHA-256 en hexadecimal (64 caracteres) del
     * documento firmado tal como el proveedor lo entrega en el momento de la
     * consulta, o {@code null} si no se pudo obtener. Solo aplica a firmas.</p>
     */
    record EvidenciaExterna(String correoFirmante, boolean firmado, boolean rechazado, Instant fechaHora,
                            String identidad, String motivoRechazo, String datosCrudosJson,
                            String huellaDocumento) {}

    /** El proveedor no recibió el documento o no se pudo comunicar con él (CU-122 FE-03). */
    class FalloDelProveedor extends RuntimeException {
        public FalloDelProveedor(String mensaje, Throwable causa) {
            super(mensaje, causa);
        }

        public FalloDelProveedor(String mensaje) {
            super(mensaje);
        }
    }
}
