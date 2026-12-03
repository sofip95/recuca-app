package co.recuca.arranque.adaptador;

import co.recuca.compartido.dominio.EstadoDeFirma;
import co.recuca.compartido.evento.CopiaFirmadaGuardada;
import co.recuca.compartido.evento.SolicitudDeFirmaEnviada;
import co.recuca.compartido.evento.SolicitudDeFirmaResuelta;
import co.recuca.contratos.aplicacion.casodeuso.RegistrarEstadoDeFirmaDelContrato;
import co.recuca.contratos.dominio.ContratoId;
import co.recuca.documental.aplicacion.casodeuso.RegistrarEstadoDeFirmaDelDocumento;
import co.recuca.documental.dominio.DocumentoId;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/**
 * Conecta los eventos de firma de M15 con el módulo dueño de cada documento
 * (DEC-200): {@code CONTRATO} → M04, {@code DOCUMENTO_EMPLEADO} → M03. Los
 * demás tipos ({@code AD_HOC} y los de módulos aplazados) no tienen dónde
 * reflejarse y se ignoran.
 *
 * <p>Vive en {@code recuca-arranque} por la misma razón que {@link
 * ReaccionesDocumentales}: es el único módulo que puede conocer a la vez a
 * M15, M04 y M03 (Arquitectura.md §3).</p>
 *
 * <h2>Captura sus excepciones</h2>
 *
 * <p>Síncrono, dentro de la transacción de M15. Si dejara escapar un fallo,
 * al enviar se perdería la solicitud ya creada en el proveedor (CU-122
 * FE-03), y al sondear se repetiría el mismo fallo en cada vuelta sin
 * registrar nunca la firma. Un reflejo desactualizado es un residuo
 * subsanable; la firma y su evidencia, no. Se registra en el log y se
 * sigue.</p>
 */
@Component
public class ReaccionesAlEstadoDeFirma {

    private static final Logger log = LoggerFactory.getLogger(ReaccionesAlEstadoDeFirma.class);

    private final RegistrarEstadoDeFirmaDelContrato contratos;
    private final RegistrarEstadoDeFirmaDelDocumento documentos;

    public ReaccionesAlEstadoDeFirma(RegistrarEstadoDeFirmaDelContrato contratos,
                                     RegistrarEstadoDeFirmaDelDocumento documentos) {
        this.contratos = contratos;
        this.documentos = documentos;
    }

    @EventListener
    public void alEnviarseAFirma(SolicitudDeFirmaEnviada evento) {
        try {
            boolean reflejado = switch (evento.documentoTipo()) {
                case "CONTRATO" -> contratos.alEnviar(ContratoId.de(evento.documentoId()),
                        evento.solicitudFirmaId()).isPresent();
                case "DOCUMENTO_EMPLEADO" -> documentos.alEnviar(DocumentoId.de(evento.documentoId())).isPresent();
                default -> true;
            };
            if (!reflejado) {
                log.warn("Solicitud de firma {}: no existe el {} {} para marcarlo pendiente de firma",
                        evento.solicitudFirmaId(), evento.documentoTipo(), evento.documentoId());
            }
        } catch (RuntimeException e) {
            log.error("Solicitud de firma {}: fallo al marcar el {} {} como pendiente de firma. La solicitud "
                    + "se mantiene; el reflejo queda desactualizado (DEC-200).",
                    evento.solicitudFirmaId(), evento.documentoTipo(), evento.documentoId(), e);
        }
    }

    /**
     * DEC-206 · la copia firmada de un documento del catálogo queda como versión
     * nueva en la ficha. Contratos y {@code AD_HOC}: la copia se descarga desde la
     * solicitud de firma, no se refleja en otro módulo.
     */
    @EventListener
    public void alGuardarseCopiaFirmada(CopiaFirmadaGuardada evento) {
        if (!"DOCUMENTO_EMPLEADO".equals(evento.documentoTipo())) {
            return;
        }
        try {
            RegistrarEstadoDeFirmaDelDocumento.ResultadoDeCopiaFirmada r = documentos.alGuardarseCopiaFirmada(
                    DocumentoId.de(evento.documentoId()), evento.hashDelOriginal(), evento.copiaFirmada(),
                    evento.ocurridoEn());
            switch (r) {
                case AGREGADA, YA_ESTABA -> { }
                case SIN_DOCUMENTO -> log.warn("Solicitud de firma {}: no existe el documento {} para guardar su "
                        + "versión firmada", evento.solicitudFirmaId(), evento.documentoId());
                case OTRA_VERSION_VIGENTE -> log.warn("Solicitud de firma {}: el documento {} tiene vigente un "
                        + "archivo distinto del que se firmó; la versión firmada no se agrega a la ficha (queda en "
                        + "la solicitud de firma)", evento.solicitudFirmaId(), evento.documentoId());
            }
        } catch (RuntimeException e) {
            log.error("Solicitud de firma {}: fallo al guardar la versión firmada del documento {}. La copia "
                    + "sigue en la solicitud de firma (DEC-206).", evento.solicitudFirmaId(), evento.documentoId(), e);
        }
    }

    @EventListener
    public void alResolverseLaFirma(SolicitudDeFirmaResuelta evento) {
        try {
            EstadoDeFirma resultado = EstadoDeFirma.desdeEstadoFinal(evento.estadoFinal());
            boolean reflejado = switch (evento.documentoTipo()) {
                case "CONTRATO" -> contratos.alResolver(ContratoId.de(evento.documentoId()), resultado,
                        evento.motivoRechazo()).isPresent();
                case "DOCUMENTO_EMPLEADO" -> documentos.alResolver(DocumentoId.de(evento.documentoId()), resultado,
                        evento.motivoRechazo()).isPresent();
                default -> true;
            };
            if (!reflejado) {
                log.warn("Solicitud de firma {}: no existe el {} {} para registrar el resultado {}",
                        evento.solicitudFirmaId(), evento.documentoTipo(), evento.documentoId(),
                        evento.estadoFinal());
            }
        } catch (RuntimeException e) {
            log.error("Solicitud de firma {}: fallo al registrar el resultado {} en el {} {}. La firma se "
                    + "mantiene; el reflejo queda desactualizado (DEC-200).",
                    evento.solicitudFirmaId(), evento.estadoFinal(), evento.documentoTipo(), evento.documentoId(), e);
        }
    }
}
