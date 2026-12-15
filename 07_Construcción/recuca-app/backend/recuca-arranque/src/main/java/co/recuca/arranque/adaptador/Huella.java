package co.recuca.arranque.adaptador;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

/** Huella SHA-256 de un archivo, común a los dos adaptadores de almacenamiento. */
final class Huella {

    private Huella() {
    }

    static String sha256(byte[] contenido) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(contenido));
        } catch (NoSuchAlgorithmException e) {
            // SHA-256 es parte del proveedor estándar de la JVM; esto no ocurre en la práctica.
            throw new IllegalStateException("SHA-256 no disponible en esta JVM", e);
        }
    }
}
