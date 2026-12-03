package co.recuca.compartido.dominio;

import java.util.Objects;
import java.util.regex.Pattern;

/**
 * Un archivo guardado en el almacenamiento de objetos (criterio C9, DEC-042).
 *
 * <p>Objeto de valor compartido por los cuatro puntos del modelo que
 * implementan el mismo patrón de cinco columnas {@code archivo_*}:
 * {@code documental.version_documento}, {@code contratos.version_plantilla},
 * {@code contratos.documento_contrato} y {@code novedades.soporte_novedad}. No
 * es una abstracción anticipada: el esquema físico ya repite estas cinco
 * columnas cuatro veces antes de que este objeto existiera; nombrarlo aquí
 * evita una quinta copia del mismo grupo de campos y de su validación.</p>
 *
 * <p>Vive en {@code recuca-compartido} y no en {@code recuca-documental}
 * porque M04 y M05 también lo necesitan, y ninguno de los tres contextos
 * puede depender de otro (Arquitectura.md §3).</p>
 */
public record ArchivoAlmacenado(
        String ruta,
        String nombreOriginal,
        String formato,
        long tamanoBytes,
        String hash) {

    private static final Pattern HASH_SHA256 = Pattern.compile("^[0-9a-f]{64}$");

    public ArchivoAlmacenado {
        Objects.requireNonNull(ruta, "La ruta del archivo es obligatoria");
        Objects.requireNonNull(nombreOriginal, "El nombre original es obligatorio");
        Objects.requireNonNull(formato, "El formato es obligatorio");
        Objects.requireNonNull(hash, "La huella del archivo es obligatoria");
        if (tamanoBytes <= 0) {
            throw new IllegalArgumentException("El tamaño del archivo debe ser positivo");
        }
        if (!HASH_SHA256.matcher(hash).matches()) {
            throw new IllegalArgumentException("La huella debe ser un SHA-256 en hexadecimal minúscula");
        }
    }
}
