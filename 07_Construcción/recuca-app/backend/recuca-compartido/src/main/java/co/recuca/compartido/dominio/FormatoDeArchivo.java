package co.recuca.compartido.dominio;

import java.io.IOException;
import java.util.Optional;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/**
 * Lista cerrada de formatos de archivo que el sistema admite (RF-DOC-05,
 * DEC-030, CU-020 paso 4).
 *
 * <p>Es un dominio de SEGURIDAD, no de configuración (comentario de
 * {@code documental.tipo_documento_formato} en V4): el administrador elige
 * entre estos cinco, sin poder incorporar uno fuera de la lista. El {@code
 * CHECK} de la base hace la misma comprobación; esta enumeración es lo que
 * hace que un valor fuera de la lista no compile en el borde de la aplicación.</p>
 *
 * <h2>{@link #detectar} y por qué existe</h2>
 *
 * <p>Arquitectura.md §6: «validación de archivos cargados contra la lista
 * cerrada de formatos admitidos, contrastando el contenido real del archivo y
 * no solo su extensión». Un cliente puede llamar {@code documento.exe} a un
 * archivo y declararlo {@code PDF}; {@link #detectar} no le cree y mira los
 * primeros bytes. Es {@code java.util.zip} puro —parte del JDK, no de una
 * librería de infraestructura— y no rompe la regla «el dominio no conoce la
 * capa externa».</p>
 *
 * <h2>Por qué vive en {@code recuca-compartido} y no en {@code recuca-documental}</h2>
 *
 * <p>Nació en M03 (CU-021), pero M11 (biblioteca documental genérica) necesita
 * exactamente la misma detección por contenido para CU-109: son el mismo
 * concepto —qué es un archivo admisible— en dos contextos que no se conocen
 * entre sí. Con un segundo consumidor real, se promueve aquí en vez de
 * duplicarse, mismo criterio que {@code HitosDeAnticipacion} (DEC-162).</p>
 */
public enum FormatoDeArchivo {
    PDF,
    JPG,
    PNG,
    DOCX,
    XLSX;

    private static final byte[] FIRMA_PDF = {'%', 'P', 'D', 'F', '-'};
    private static final byte[] FIRMA_PNG = {(byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n'};
    private static final byte[] FIRMA_JPG = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF};
    private static final byte[] FIRMA_ZIP = {'P', 'K', 0x03, 0x04};

    /**
     * Determina el formato a partir del contenido real, no de un nombre ni de
     * una extensión. PDF, PNG y JPG se reconocen por su firma de cabecera.
     * DOCX y XLSX son los dos formatos OOXML admitidos —ambos son un ZIP— y se
     * distinguen mirando qué carpeta interna contienen: {@code word/} para un
     * documento, {@code xl/} para un libro. Cualquier otro contenido, incluido
     * un ZIP que no sea ninguno de los dos, no coincide con nada de la lista
     * cerrada.
     */
    public static Optional<FormatoDeArchivo> detectar(byte[] contenido) {
        if (empiezaCon(contenido, FIRMA_PDF)) return Optional.of(PDF);
        if (empiezaCon(contenido, FIRMA_PNG)) return Optional.of(PNG);
        if (empiezaCon(contenido, FIRMA_JPG)) return Optional.of(JPG);
        if (empiezaCon(contenido, FIRMA_ZIP)) return detectarOoxml(contenido);
        return Optional.empty();
    }

    private static boolean empiezaCon(byte[] contenido, byte[] firma) {
        if (contenido == null || contenido.length < firma.length) return false;
        for (int i = 0; i < firma.length; i++) {
            if (contenido[i] != firma[i]) return false;
        }
        return true;
    }

    private static Optional<FormatoDeArchivo> detectarOoxml(byte[] contenido) {
        try (ZipInputStream zip = new ZipInputStream(new java.io.ByteArrayInputStream(contenido))) {
            ZipEntry entrada;
            while ((entrada = zip.getNextEntry()) != null) {
                String nombre = entrada.getName();
                if (nombre.startsWith("word/")) return Optional.of(DOCX);
                if (nombre.startsWith("xl/")) return Optional.of(XLSX);
            }
            return Optional.empty();
        } catch (IOException e) {
            // Un ZIP corrupto o truncado no es ninguno de los formatos admitidos;
            // no es un fallo del sistema, es un archivo que se rechaza (FE-01).
            return Optional.empty();
        }
    }
}
