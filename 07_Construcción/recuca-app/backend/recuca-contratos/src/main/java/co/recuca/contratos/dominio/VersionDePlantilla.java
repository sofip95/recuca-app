package co.recuca.contratos.dominio;

import co.recuca.compartido.dominio.ArchivoAlmacenado;

import java.time.Instant;
import java.util.List;
import java.util.Objects;

/**
 * Una versión del archivo de una plantilla (CU-036 FA-02), con los campos
 * variables que declara. Inmutable: una plantilla corregida es una versión
 * nueva, y un documento ya generado sigue apuntando a la versión exacta que
 * lo produjo ({@code contratos.documento_contrato.version_plantilla_id}).
 *
 * @param id nulo mientras no se ha persistido.
 */
public record VersionDePlantilla(Long id, PlantillaContratoId plantillaId, int numero, ArchivoAlmacenado archivo,
                                 Instant creadaEn, boolean vigente, List<CampoDePlantilla> campos) {

    public VersionDePlantilla {
        Objects.requireNonNull(plantillaId, "La versión pertenece a una plantilla");
        if (numero < 1) throw new IllegalArgumentException("El número de versión empieza en 1");
        Objects.requireNonNull(archivo, "La versión necesita su archivo");
        Objects.requireNonNull(creadaEn, "La versión necesita su fecha");
        campos = List.copyOf(campos);
    }
}
