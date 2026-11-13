package co.recuca.contratos.aplicacion.casodeuso;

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
 * <p>Sin asiento de auditoría propio: el envío y el resultado ya quedan
 * auditados por M15 ({@code SOLICITUD_FIRMA_ENVIADA}, {@code
 * SOLICITUD_FIRMA_COMPLETADA}, {@code SOLICITUD_FIRMA_RECHAZADA}) con la
 * referencia al contrato; esto es solo su reflejo.</p>
 *
 * <p>Un contrato que no existe devuelve vacío en vez de fallar: el evento
 * trae una referencia polimórfica y el suscriptor no debe tumbar la
 * operación de firma por eso.</p>
 */
public class RegistrarEstadoDeFirmaDelContrato {

    private final ContratoRepositorio contratos;

    public RegistrarEstadoDeFirmaDelContrato(ContratoRepositorio contratos) {
        this.contratos = contratos;
    }

    /** El contrato se envió a firma. */
    public Optional<Contrato> alEnviar(ContratoId id) {
        return contratos.porId(id).map(contrato -> {
            contrato.marcarEnviadoAFirma();
            return contratos.guardar(contrato);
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
