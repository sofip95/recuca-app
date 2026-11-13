package co.recuca.documental.aplicacion.casodeuso;

import co.recuca.compartido.dominio.EstadoDeFirma;
import co.recuca.documental.aplicacion.puerto.DocumentoEmpleadoRepositorio;
import co.recuca.documental.dominio.DocumentoEmpleado;
import co.recuca.documental.dominio.DocumentoId;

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
}
