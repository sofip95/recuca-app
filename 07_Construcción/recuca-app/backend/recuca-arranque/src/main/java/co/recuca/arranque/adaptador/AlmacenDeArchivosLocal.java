package co.recuca.arranque.adaptador;

import co.recuca.compartido.dominio.ArchivoAlmacenado;
import co.recuca.compartido.dominio.AlmacenDeArchivos;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.UUID;

/**
 * Adaptador de filesystem local del puerto {@link AlmacenDeArchivos} (DEC-155).
 *
 * <p><b>Es un marcador de posición explícito para desarrollo, no el
 * adaptador final.</b> DEC-042 exige el bucket S3 nativo de Railway en
 * producción; ese adaptador queda como trabajo futuro documentado. Este
 * cumple exactamente el mismo contrato —recibe bytes, devuelve una ruta,
 * un tamaño y una huella SHA-256— para que sustituirlo no toque ningún caso
 * de uso.</p>
 *
 * <h2>El nombre del archivo en disco no es el nombre original</h2>
 *
 * <p>{@code ruta} combina un UUID con la extensión del formato, nunca el
 * nombre que la persona escribió: dos cargas del mismo tipo de documento con
 * el mismo nombre no deben pisarse en disco, y un nombre de archivo con
 * caracteres que el sistema operativo no admite no debe poder tumbar una
 * carga. El nombre original se conserva aparte, en
 * {@link ArchivoAlmacenado#nombreOriginal()}, para mostrarlo y para la
 * descarga.</p>
 */
@Component
public class AlmacenDeArchivosLocal implements AlmacenDeArchivos {

    private final Path raiz;

    public AlmacenDeArchivosLocal(@Value("${recuca.almacenamiento.raiz}") String raiz) {
        this.raiz = Path.of(raiz).toAbsolutePath().normalize();
        try {
            Files.createDirectories(this.raiz);
        } catch (IOException e) {
            throw new UncheckedIOException(
                    "No se pudo preparar la carpeta de almacenamiento local " + this.raiz, e);
        }
    }

    @Override
    public ArchivoAlmacenado guardar(String carpeta, String nombreOriginal, String formato, byte[] contenido) {
        String hash = sha256(contenido);
        String ruta = carpeta + "/" + UUID.randomUUID() + "." + formato.toLowerCase();
        Path destino = destinoSeguro(ruta);

        try {
            Files.createDirectories(destino.getParent());
            Files.write(destino, contenido);
        } catch (IOException e) {
            // CU-021 FE-04: si el almacenamiento falla, no debe quedar ninguna
            // referencia en la base. Lanzar aquí, antes de que el caso de uso
            // llegue a construir la entidad, es lo que lo garantiza: nada se
            // inserta todavía en este punto de la ejecución.
            throw new UncheckedIOException("No se pudo guardar el archivo en " + destino, e);
        }

        return new ArchivoAlmacenado(ruta, nombreOriginal, formato, contenido.length, hash);
    }

    @Override
    public byte[] leer(String ruta) {
        try {
            return Files.readAllBytes(destinoSeguro(ruta));
        } catch (IOException e) {
            throw new UncheckedIOException("No se pudo leer el archivo " + ruta, e);
        }
    }

    /**
     * Resuelve la ruta contra la raíz y comprueba que el resultado sigue
     * dentro de ella. La única entrada externa de {@code leer} es la columna
     * {@code archivo_ruta}, que este mismo adaptador escribió con un UUID —no
     * hay hoy ninguna vía para que contenga {@code ../}—, pero la
     * comprobación es barata y cierra la clase de fallo de raíz si alguna vez
     * cambia esa condición (path traversal, OWASP A01).
     */
    private Path destinoSeguro(String ruta) {
        Path destino = raiz.resolve(ruta).normalize();
        if (!destino.startsWith(raiz)) {
            throw new IllegalArgumentException("Ruta de archivo fuera del almacenamiento: " + ruta);
        }
        return destino;
    }

    private static String sha256(byte[] contenido) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(contenido));
        } catch (NoSuchAlgorithmException e) {
            // SHA-256 es parte del proveedor estándar de la JVM; esto no ocurre en la práctica.
            throw new IllegalStateException("SHA-256 no disponible en esta JVM", e);
        }
    }
}
