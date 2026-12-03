package co.recuca.novedades.aplicacion.casodeuso;

import co.recuca.compartido.auditoria.AccionAuditable;
import co.recuca.compartido.auditoria.AsientoAuditoria;
import co.recuca.compartido.auditoria.Auditor;
import co.recuca.compartido.auditoria.Instantanea;
import co.recuca.compartido.auditoria.OrigenDelCambio;
import co.recuca.compartido.auditoria.ResultadoDeLaAccion;
import co.recuca.compartido.dominio.EmpleadoId;
import co.recuca.novedades.aplicacion.puerto.NovedadRepositorio;
import co.recuca.novedades.dominio.EstadoDeNovedad;
import co.recuca.novedades.dominio.NovedadDeAusentismo;
import co.recuca.novedades.dominio.NovedadId;

import java.util.List;

/**
 * RN-14 · reacción de M05 al retiro de un empleado (evento {@code
 * EmpleadoRetirado}): cancela sus solicitudes de ausentismo pendientes.
 *
 * <p>Era uno de los cinco suscriptores que el propio evento documentaba
 * (DEC-166, mismo mecanismo que {@code CancelarSolicitudesDeCargaPorRetiro}
 * de M03, DEC-165). Solo lo {@code PENDIENTE}: una novedad {@code APROBADA}
 * ya es un hecho decidido, no una solicitud en curso (ver {@code
 * EstadoDeNovedad#esCancelablePorRetiro}).</p>
 *
 * <p>Sin {@code GestorDeTransacciones} propio, mismo motivo que su análogo
 * de M03: quien invoca esto ya participa en la transacción de CU-017.</p>
 */
public class CancelarNovedadesPendientesPorRetiro {

    private final NovedadRepositorio novedades;
    private final Auditor auditor;

    public CancelarNovedadesPendientesPorRetiro(NovedadRepositorio novedades, Auditor auditor) {
        this.novedades = novedades;
        this.auditor = auditor;
    }

    public List<NovedadDeAusentismo> ejecutar(EmpleadoId empleadoId) {
        List<NovedadDeAusentismo> canceladas = novedades.cancelarPendientesPorRetiro(empleadoId);
        for (NovedadDeAusentismo novedad : canceladas) {
            auditar(novedad);
        }
        return canceladas;
    }

    private void auditar(NovedadDeAusentismo novedad) {
        auditor.registrarConLaOperacion(new AsientoAuditoria(
                AccionAuditable.NOVEDAD_CANCELADA_POR_RETIRO,
                ResultadoDeLaAccion.EXITOSO,
                "novedad_ausentismo",
                novedad.id().map(NovedadId::valor).orElse(null),
                null, null, false,
                novedad.empleadoId(),
                Instantanea.de().con("estado", EstadoDeNovedad.PENDIENTE.name()).json(),
                Instantanea.de().con("estado", novedad.estado().name()).json(),
                "Cancelada automáticamente por el retiro del empleado (RN-14, CU-017)",
                OrigenDelCambio.SISTEMA,
                null,
                novedad.periodoLaboralId()));
    }
}
