package co.recuca.firma.aplicacion.casodeuso;

import co.recuca.compartido.auditoria.AccionAuditable;
import co.recuca.compartido.auditoria.AsientoAuditoria;
import co.recuca.compartido.auditoria.Auditor;
import co.recuca.compartido.auditoria.Instantanea;
import co.recuca.compartido.auditoria.OrigenDelCambio;
import co.recuca.compartido.auditoria.ResultadoDeLaAccion;
import co.recuca.compartido.dominio.EmpleadoId;
import co.recuca.compartido.dominio.Reloj;
import co.recuca.compartido.evento.PublicadorDeEventos;
import co.recuca.compartido.evento.SolicitudDeFirmaResuelta;
import co.recuca.firma.aplicacion.puerto.ProveedorDeFirmaDigital;
import co.recuca.firma.aplicacion.puerto.SolicitudDeFirmaRepositorio;
import co.recuca.firma.dominio.EstadoDeLaSolicitud;
import co.recuca.firma.dominio.SolicitudDeFirma;
import co.recuca.firma.dominio.SolicitudDeFirmaId;

import java.util.List;

/**
 * RN-14 · reacción de M15 al retiro de un empleado (evento {@code
 * EmpleadoRetirado}): cancela como cualquier otro proceso en curso las
 * solicitudes de firma pendientes en las que sea firmante (CU-122, CU-123
 * FE-04), sin que eso bloquee el retiro (Arquitectura.md §4: "sin
 * precondiciones bloqueantes").
 *
 * <p>Mismo mecanismo que {@code CancelarNovedadesPendientesPorRetiro} (M05,
 * DEC-166): sin {@code GestorDeTransacciones} propio, porque quien invoca
 * esto ya participa en la transacción de CU-017.</p>
 *
 * <p>Publica {@code SolicitudDeFirmaResuelta} por cada solicitud cancelada:
 * es el evento que, cuando exista su suscriptor en {@code contratos}
 * (pendiente de CU-034/035/036, DEC-097), mantendrá
 * {@code contratos.contrato.pendiente_de_firma} al día.</p>
 */
public class CancelarSolicitudesDeFirmaPorRetiro {

    private final SolicitudDeFirmaRepositorio solicitudes;
    private final ProveedorDeFirmaDigital proveedor;
    private final Auditor auditor;
    private final PublicadorDeEventos eventos;
    private final Reloj reloj;

    public CancelarSolicitudesDeFirmaPorRetiro(SolicitudDeFirmaRepositorio solicitudes,
                                               ProveedorDeFirmaDigital proveedor, Auditor auditor,
                                               PublicadorDeEventos eventos, Reloj reloj) {
        this.solicitudes = solicitudes;
        this.proveedor = proveedor;
        this.auditor = auditor;
        this.eventos = eventos;
        this.reloj = reloj;
    }

    public List<SolicitudDeFirma> ejecutar(EmpleadoId empleadoId) {
        List<SolicitudDeFirma> canceladas = solicitudes.cancelarPendientesPorRetiro(empleadoId);
        for (SolicitudDeFirma solicitud : canceladas) {
            // Mejor esfuerzo: un fallo del proveedor no debe revertir la
            // cancelación ya persistida en Recuca ni el retiro del empleado
            // que la disparó (CU-017, Arquitectura.md §4, "sin precondiciones
            // bloqueantes"). Antes no se intentaba en absoluto (hallazgo de
            // revisión): el enlace de firma quedaba vivo en el proveedor.
            try {
                solicitud.referenciaProveedor().ifPresent(proveedor::cancelar);
            } catch (RuntimeException e) {
                // El detalle se pierde a propósito (mismo criterio que
                // ActualizarEstadoDeSolicitudesDeFirma): esta capa no conoce
                // un logger.
            }
            auditar(solicitud, empleadoId);
            eventos.publicar(new SolicitudDeFirmaResuelta(
                    solicitud.id().map(SolicitudDeFirmaId::valor).orElseThrow(),
                    solicitud.documentoTipo(), solicitud.documentoId(), solicitud.estado().name(), null,
                    reloj.ahora()));
        }
        return canceladas;
    }

    private void auditar(SolicitudDeFirma solicitud, EmpleadoId empleadoId) {
        auditor.registrarConLaOperacion(new AsientoAuditoria(
                AccionAuditable.SOLICITUD_FIRMA_CANCELADA_POR_RETIRO,
                ResultadoDeLaAccion.EXITOSO,
                "solicitud_firma",
                solicitud.id().map(SolicitudDeFirmaId::valor).orElse(null),
                null, null, false,
                empleadoId,
                Instantanea.de().con("estado", EstadoDeLaSolicitud.PENDIENTE_DE_FIRMA.name()).json(),
                Instantanea.de().con("estado", solicitud.estado().name()).json(),
                "Cancelada automáticamente por el retiro del empleado firmante (RN-14, CU-017)",
                OrigenDelCambio.SISTEMA,
                null));
    }
}
