package co.recuca.capacitaciones.aplicacion.puerto;

/**
 * CU-073 · código único de la sesión, enlace de confirmación e imagen del QR.
 * La librería (ZXing) y la URL pública de la aplicación son infraestructura:
 * las implementa recuca-arranque.
 */
public interface CodigosQr {

    /** Un identificador aleatorio, único e irrepetible, apto para una URL (CU-073 paso 1). */
    String nuevoCodigo();

    /** El enlace de confirmación al que apunta el QR (CU-073 paso 2, RF-CAP-05). */
    String enlaceDeConfirmacion(String codigo);

    /** La imagen PNG del QR que codifica {@code contenido}. */
    byte[] imagenPng(String contenido);
}
