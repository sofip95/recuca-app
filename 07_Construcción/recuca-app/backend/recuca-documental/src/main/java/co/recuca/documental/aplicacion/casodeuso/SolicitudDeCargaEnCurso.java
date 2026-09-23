package co.recuca.documental.aplicacion.casodeuso;

import co.recuca.compartido.dominio.ErrorDeDominio;
import co.recuca.documental.dominio.EstadoDeSolicitud;
import co.recuca.documental.dominio.SolicitudDeCargaId;
import co.recuca.documental.dominio.TipoDocumentoId;

/**
 * CU-022 FE-01 y CU-024 FE-01 · ya hay una solicitud en curso para ese tipo de
 * documento.
 *
 * <p>No es un rechazo sino un desvío, mismo principio que {@code
 * SolicitudEnCurso} de M02: el sistema «informa y ofrece consultarla en lugar
 * de duplicarla», y para poder ofrecerla hay que decir cuál es.</p>
 */
public class SolicitudDeCargaEnCurso extends ErrorDeDominio {

    private final transient SolicitudDeCargaId solicitudId;
    private final transient EstadoDeSolicitud estado;
    private final transient TipoDocumentoId tipoDocumentoId;

    public SolicitudDeCargaEnCurso(SolicitudDeCargaId solicitudId, EstadoDeSolicitud estado,
                                   TipoDocumentoId tipoDocumentoId) {
        super("SOLICITUD_DE_CARGA_EN_CURSO",
                "Ya existe una solicitud " + textoDe(estado) + " para ese tipo de documento. "
                + "Corresponde consultarla, no duplicarla (CU-022 FE-01, CU-024 FE-01).");
        this.solicitudId = solicitudId;
        this.estado = estado;
        this.tipoDocumentoId = tipoDocumentoId;
    }

    private static String textoDe(EstadoDeSolicitud estado) {
        return estado == EstadoDeSolicitud.VIGENTE ? "vigente" : "pendiente de aprobación";
    }

    /** A cuál lleva la interfaz para consultarla. */
    public SolicitudDeCargaId solicitudId() {
        return solicitudId;
    }

    public EstadoDeSolicitud estado() {
        return estado;
    }

    public TipoDocumentoId tipoDocumentoId() {
        return tipoDocumentoId;
    }
}
