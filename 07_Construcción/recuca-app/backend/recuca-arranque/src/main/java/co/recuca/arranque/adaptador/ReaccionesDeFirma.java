package co.recuca.arranque.adaptador;

import co.recuca.compartido.evento.EmpleadoRetirado;
import co.recuca.firma.aplicacion.casodeuso.CancelarSolicitudesDeFirmaPorRetiro;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/**
 * Conecta {@code EmpleadoRetirado} (M02) con la reacción de M15 (RN-14),
 * quinto suscriptor que la propia documentación del evento ya anticipaba
 * (Arquitectura.md §4, Javadoc de {@code EmpleadoRetirado}).
 *
 * <p>Mismo mecanismo que {@link ReaccionesDeNovedades}: esta clase también
 * captura sus excepciones — una solicitud de firma sin cancelar es un
 * residuo subsanable, no el estado inválido que sí revierte el retiro en
 * {@link ReaccionesDeSeguridad}.</p>
 */
@Component
public class ReaccionesDeFirma {

    private static final Logger log = LoggerFactory.getLogger(ReaccionesDeFirma.class);

    private final CancelarSolicitudesDeFirmaPorRetiro cancelar;

    public ReaccionesDeFirma(CancelarSolicitudesDeFirmaPorRetiro cancelar) {
        this.cancelar = cancelar;
    }

    @EventListener
    public void alRetirarseUnEmpleado(EmpleadoRetirado evento) {
        try {
            int canceladas = cancelar.ejecutar(evento.empleadoId()).size();
            log.info("Retiro del empleado {}: {} solicitud(es) de firma pendientes canceladas (RN-14)",
                    evento.empleadoId(), canceladas);
        } catch (RuntimeException e) {
            log.error("Retiro del empleado {}: fallo al cancelar sus solicitudes de firma pendientes. "
                    + "El retiro se mantiene; queda un residuo subsanable (RN-14, CU-017 paso 9).",
                    evento.empleadoId(), e);
        }
    }
}
