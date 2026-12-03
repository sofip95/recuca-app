package co.recuca.documental.aplicacion.casodeuso;

import co.recuca.compartido.dominio.ArchivoAlmacenado;
import co.recuca.compartido.dominio.EstadoDeFirma;
import co.recuca.documental.aplicacion.puerto.DocumentoEmpleadoRepositorio;
import co.recuca.documental.dominio.DocumentoEmpleado;
import co.recuca.documental.dominio.DocumentoId;
import co.recuca.documental.dominio.OrigenDeLaVersion;
import co.recuca.documental.dominio.VersionDocumento;

import java.time.Instant;
import java.util.Optional;

/**
 * Reflejo en la ficha de en qué va la firma de un documento del empleado
 * enviado a M15 en modo «Documento del catálogo» (DEC-200).
 *
 * <p>Antes no existía: el documento se guardaba en la ficha al enviarlo y
 * seguía {@code VIGENTE} sin ninguna marca aunque el firmante lo rechazara
 * (DEC-199, solicitud #17). Ahora la ficha muestra si la firma está
 * pendiente, firmada, rechazada (con el motivo) o cancelada. El rechazo no
 * retira el documento: lo decide el administrador.</p>
 *
 * <p>Mismo criterio que {@code RegistrarEstadoDeFirmaDelContrato} (M04): lo
 * invoca un {@code @EventListener} síncrono dentro de la transacción de M15,
 * sin auditoría propia (M15 ya audita el envío y el resultado), y un
 * documento inexistente devuelve vacío en vez de fallar.</p>
 */
public class RegistrarEstadoDeFirmaDelDocumento {

    private final DocumentoEmpleadoRepositorio documentos;

    public RegistrarEstadoDeFirmaDelDocumento(DocumentoEmpleadoRepositorio documentos) {
        this.documentos = documentos;
    }

    /** El documento se envió a firma. */
    public Optional<DocumentoEmpleado> alEnviar(DocumentoId id) {
        return documentos.porId(id).map(documento -> {
            documento.marcarEnviadoAFirma();
            return documentos.guardar(documento);
        });
    }

    /** La solicitud de firma del documento terminó. */
    public Optional<DocumentoEmpleado> alResolver(DocumentoId id, EstadoDeFirma resultado, String motivoRechazo) {
        return documentos.porId(id).map(documento -> {
            documento.registrarResultadoDeFirma(resultado, motivoRechazo);
            return documentos.guardar(documento);
        });
    }

    /** Qué pasó con la copia firmada (DEC-206). */
    public enum ResultadoDeCopiaFirmada {
        /** Quedó como versión nueva y vigente del documento. */
        AGREGADA,
        /** La versión vigente ya es esa copia (el evento llegó dos veces). */
        YA_ESTABA,
        /** El documento no existe o no tiene versiones. */
        SIN_DOCUMENTO,
        /**
         * La versión vigente no es el archivo que se envió a firma: alguien cargó
         * otro mientras la firma estaba en curso. No se apila el firmado encima;
         * sigue disponible desde la solicitud de firma.
         */
        OTRA_VERSION_VIGENTE
    }

    /**
     * DEC-206 · la copia firmada que M15 guardó queda como versión nueva del
     * documento, con origen {@link OrigenDeLaVersion#FIRMA_DIGITAL} y sin
     * {@code cargadoPor}. A diferencia de una carga del administrador (CU-021
     * FA-01), NO pasa por {@link DocumentoEmpleado#actualizarClasificacion}: el
     * estado de firma sigue {@code FIRMADO}, porque esta versión es justamente la
     * firmada. Sin auditoría propia, mismo criterio que {@link #alResolver}.
     *
     * @param hashDelOriginal huella del archivo que se envió a firma; la versión
     *                        vigente debe ser ese archivo para que el firmado la suceda.
     */
    public ResultadoDeCopiaFirmada alGuardarseCopiaFirmada(DocumentoId id, String hashDelOriginal,
                                                           ArchivoAlmacenado copia, Instant ahora) {
        if (documentos.porId(id).isEmpty()) {
            return ResultadoDeCopiaFirmada.SIN_DOCUMENTO;
        }
        Optional<VersionDocumento> vigente = documentos.versionVigenteDe(id);
        if (vigente.isEmpty()) {
            return ResultadoDeCopiaFirmada.SIN_DOCUMENTO;
        }
        String hashVigente = vigente.get().archivo().hash();
        if (hashVigente.equals(copia.hash())) {
            return ResultadoDeCopiaFirmada.YA_ESTABA;
        }
        if (!hashVigente.equals(hashDelOriginal)) {
            return ResultadoDeCopiaFirmada.OTRA_VERSION_VIGENTE;
        }
        documentos.agregarVersion(VersionDocumento.siguiente(id, vigente.get().numero(), copia, ahora, null,
                OrigenDeLaVersion.FIRMA_DIGITAL, null));
        return ResultadoDeCopiaFirmada.AGREGADA;
    }
}
