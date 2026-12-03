package co.recuca.documental.aplicacion.casodeuso;

import co.recuca.compartido.auditoria.AccionAuditable;
import co.recuca.compartido.auditoria.AsientoAuditoria;
import co.recuca.compartido.auditoria.Auditor;
import co.recuca.compartido.auditoria.Instantanea;
import co.recuca.compartido.auditoria.OrigenDelCambio;
import co.recuca.compartido.auditoria.ResultadoDeLaAccion;
import co.recuca.compartido.dominio.EmpleadoId;
import co.recuca.documental.aplicacion.puerto.SolicitudDeCargaRepositorio;
import co.recuca.documental.dominio.SolicitudDeCargaDeDocumento;
import co.recuca.documental.dominio.SolicitudDeCargaId;

import java.util.List;

/**
 * RN-14 · reacción de M03 al retiro de un empleado (evento {@code
 * EmpleadoRetirado}): cancela sus solicitudes de carga en curso.
 *
 * <p>El suscriptor que {@code SolicitudesDeActualizacion} (M02) documentaba
 * como «cuando exista» — existía desde CU-022, pero nada lo conectaba al
 * evento hasta esta tanda (DEC-165). Auditado con {@code
 * SOLICITUD_CANCELADA_POR_RETIRO}, literal del Anexo H transcrito desde el
 * principio del proyecto y nunca emitido hasta ahora.</p>
 *
 * <p>Sin {@code GestorDeTransacciones} propio: quien invoca esto es un
 * {@code @EventListener} síncrono que ya participa en la transacción de
 * CU-017 (la del evento), y una segunda demarcación aquí no añadiría nada.</p>
 */
public class CancelarSolicitudesDeCargaPorRetiro {

    private final SolicitudDeCargaRepositorio solicitudes;
    private final Auditor auditor;

    public CancelarSolicitudesDeCargaPorRetiro(SolicitudDeCargaRepositorio solicitudes, Auditor auditor) {
        this.solicitudes = solicitudes;
        this.auditor = auditor;
    }

    public List<SolicitudDeCargaDeDocumento> ejecutar(EmpleadoId empleadoId) {
        List<SolicitudDeCargaDeDocumento> canceladas = solicitudes.cancelarPorRetiro(empleadoId);
        for (SolicitudDeCargaDeDocumento solicitud : canceladas) {
            auditar(solicitud);
        }
        return canceladas;
    }

    private void auditar(SolicitudDeCargaDeDocumento solicitud) {
        auditor.registrarConLaOperacion(new AsientoAuditoria(
                AccionAuditable.SOLICITUD_CANCELADA_POR_RETIRO,
                ResultadoDeLaAccion.EXITOSO,
                "solicitud_habilitacion",
                solicitud.id().map(SolicitudDeCargaId::valor).orElse(null),
                null, null, false,
                solicitud.empleadoId(),
                Instantanea.de().con("estado", "EN_CURSO").json(),
                Instantanea.de().con("estado", solicitud.estado().name()).json(),
                "Cancelada automáticamente por el retiro del empleado (RN-14, CU-017)",
                OrigenDelCambio.SISTEMA,
                null,
                solicitud.periodoLaboralId()));
    }
}
