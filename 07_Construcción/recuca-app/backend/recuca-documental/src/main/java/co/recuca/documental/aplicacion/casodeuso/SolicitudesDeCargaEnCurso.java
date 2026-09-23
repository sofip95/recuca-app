package co.recuca.documental.aplicacion.casodeuso;

import co.recuca.compartido.dominio.EmpleadoId;
import co.recuca.documental.aplicacion.puerto.SolicitudDeCargaRepositorio;
import co.recuca.documental.dominio.SolicitudDeCargaDeDocumento;
import co.recuca.documental.dominio.TipoDocumentoId;

/**
 * La comprobación que CU-022 y CU-024 hacen igual antes de crear una
 * solicitud: que el empleado no tenga ya una en curso para el mismo tipo de
 * documento (CU-022 FE-01, CU-024 FE-01).
 *
 * <p>Es responsabilidad entera del código y no de la base, mismo motivo que
 * {@code CamposHabilitables.exigirQueNoHayaOtraEnCurso} en M02: no hay
 * restricción de unicidad posible sobre «tipo de documento pedido por un
 * empleado que ya tiene otra solicitud del mismo tipo en curso», porque el
 * tipo de documento y el estado en curso son dos condiciones combinadas que
 * un índice no puede expresar sin más columnas de las que la tabla tiene
 * sentido para llevar.</p>
 */
class SolicitudesDeCargaEnCurso {

    private final SolicitudDeCargaRepositorio solicitudes;

    SolicitudesDeCargaEnCurso(SolicitudDeCargaRepositorio solicitudes) {
        this.solicitudes = solicitudes;
    }

    void exigirQueNoHayaOtraEnCurso(EmpleadoId empleadoId, TipoDocumentoId tipoDocumentoId) {
        for (SolicitudDeCargaDeDocumento enCurso : solicitudes.enCursoDe(empleadoId)) {
            if (enCurso.tipoDocumentoId().equals(tipoDocumentoId)) {
                throw new SolicitudDeCargaEnCurso(enCurso.id().orElseThrow(), enCurso.estado(), tipoDocumentoId);
            }
        }
    }
}
