package co.recuca.contratos.dominio;

import co.recuca.compartido.dominio.ArchivoAlmacenado;
import co.recuca.compartido.dominio.CuentaAccesoId;

import java.time.Instant;
import java.util.Objects;

/**
 * El documento de un contrato generado desde una plantilla (CU-034,
 * {@code contratos.documento_contrato}). RN-19: regenerar crea uno nuevo
 * con el número siguiente y deja el anterior como no vigente; ninguno se
 * borra ni se modifica.
 *
 * @param id nulo mientras no se ha persistido.
 * @param versionPlantillaId la versión exacta de la plantilla que lo produjo.
 */
public record DocumentoDeContrato(Long id, ContratoId contratoId, int numero, long versionPlantillaId,
                                  ArchivoAlmacenado archivo, Instant generadoEn, CuentaAccesoId generadoPor,
                                  boolean vigente) {

    public DocumentoDeContrato {
        Objects.requireNonNull(contratoId, "El documento pertenece a un contrato");
        if (numero < 1) throw new IllegalArgumentException("El número de documento empieza en 1");
        Objects.requireNonNull(archivo, "El documento necesita su archivo");
        Objects.requireNonNull(generadoEn, "El documento necesita su fecha");
    }
}
