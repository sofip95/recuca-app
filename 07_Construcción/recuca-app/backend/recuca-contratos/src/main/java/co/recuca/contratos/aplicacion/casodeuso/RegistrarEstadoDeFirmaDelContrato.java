package co.recuca.contratos.aplicacion.casodeuso;

import co.recuca.compartido.auditoria.AccionAuditable;
import co.recuca.compartido.auditoria.AsientoAuditoria;
import co.recuca.compartido.auditoria.Auditor;
import co.recuca.compartido.auditoria.Instantanea;
import co.recuca.compartido.auditoria.OrigenDelCambio;
import co.recuca.compartido.auditoria.ResultadoDeLaAccion;
import co.recuca.compartido.dominio.EstadoDeFirma;
import co.recuca.contratos.aplicacion.puerto.ContratoRepositorio;
import co.recuca.contratos.dominio.Contrato;
import co.recuca.contratos.dominio.ContratoId;

import java.util.Optional;

/**
 * CU-035 · la parte de «enviar el contrato a firma» que le toca a M04: llevar
 * en el contrato el reflejo de en qué va su firma (DEC-200). El envío en sí y
 * la evidencia son de M15 (CU-122 a CU-124).
 *
 * <p>Lo invoca un {@code @EventListener} síncrono ({@code
 * ReaccionesAlEstadoDeFirma}) que ya participa en la transacción de M15, por
 * eso no tiene {@code GestorDeTransacciones} propio (mismo criterio que
 * {@code CancelarSolicitudesDeCargaPorRetiro}).</p>
 *
 * <p>Auditoría: el envío deja {@code CONTRATO_ENVIADO_A_FIRMA} (CU-035 paso
 * 5, literal del Anexo H), con la solicitud de firma que lo puso en
 * circulación; quién lo envió está en el {@code SOLICITUD_FIRMA_ENVIADA} de
 * M15. El resultado no se audita aquí: M15 ya registra {@code
 * SOLICITUD_FIRMA_COMPLETADA} o {@code _RECHAZADA} con la referencia al
 * contrato.</p>
 *
 * <p>Un contrato que no existe devuelve vacío en vez de fallar: el evento
 * trae una referencia polimórfica y el suscriptor no debe tumbar la
 * operación de firma por eso.</p>
 */
public class RegistrarEstadoDeFirmaDelContrato {

    private final ContratoRepositorio contratos;
    private final Auditor auditor;

    public RegistrarEstadoDeFirmaDelContrato(ContratoRepositorio contratos, Auditor auditor) {
        this.contratos = contratos;
        this.auditor = auditor;
    }

    /** El contrato se envió a firma con la solicitud {@code solicitudFirmaId} de M15. */
    public Optional<Contrato> alEnviar(ContratoId id, long solicitudFirmaId) {
        return contratos.porId(id).map(contrato -> {
            contrato.marcarEnviadoAFirma();
            Contrato guardado = contratos.guardar(contrato);
            auditor.registrarConLaOperacion(new AsientoAuditoria(
                    AccionAuditable.CONTRATO_ENVIADO_A_FIRMA,
                    ResultadoDeLaAccion.EXITOSO,
                    "contrato",
                    id.valor(),
                    null, null, false,
                    guardado.empleadoId(),
                    null,
                    Instantanea.de().con("estadoFirma", EstadoDeFirma.PENDIENTE.name())
                            .con("solicitudFirma", solicitudFirmaId).json(),
                    "Contrato en circulación para firma (CU-035), solicitud de firma #" + solicitudFirmaId,
                    OrigenDelCambio.SISTEMA,
                    null,
                    guardado.periodoLaboralId()));
            return guardado;
        });
    }

    /** La solicitud de firma del contrato terminó. */
    public Optional<Contrato> alResolver(ContratoId id, EstadoDeFirma resultado, String motivoRechazo) {
        return contratos.porId(id).map(contrato -> {
            contrato.registrarResultadoDeFirma(resultado, motivoRechazo);
            return contratos.guardar(contrato);
        });
    }
}
