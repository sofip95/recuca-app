package co.recuca.arranque.adaptador;

import co.recuca.compartido.evento.EmpleadoRetirado;
import co.recuca.novedades.aplicacion.casodeuso.CancelarNovedadesPendientesPorRetiro;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/**
 * Conecta {@code EmpleadoRetirado} (M02) con la reacción de M05 (DEC-166).
 *
 * <p>Mismo mecanismo que {@link ReaccionesDocumentales} (M03, DEC-165): esta
 * clase también captura sus excepciones — una solicitud de ausentismo sin
 * cancelar es un residuo subsanable, no el estado inválido que sí revierte
 * el retiro en {@link ReaccionesDeSeguridad}.</p>
 */
@Component
public class ReaccionesDeNovedades {

    private static final Logger log = LoggerFactory.getLogger(ReaccionesDeNovedades.class);

    private final CancelarNovedadesPendientesPorRetiro cancelar;

    public ReaccionesDeNovedades(CancelarNovedadesPendientesPorRetiro cancelar) {
        this.cancelar = cancelar;
    }

    @EventListener
    public void alRetirarseUnEmpleado(EmpleadoRetirado evento) {
        try {
            int canceladas = cancelar.ejecutar(evento.empleadoId()).size();
            log.info("Retiro del empleado {}: {} solicitud(es) de ausentismo pendientes canceladas (RN-14)",
                    evento.empleadoId(), canceladas);
        } catch (RuntimeException e) {
            log.error("Retiro del empleado {}: fallo al cancelar sus solicitudes de ausentismo pendientes. "
                    + "El retiro se mantiene; queda un residuo subsanable (RN-14, CU-017 paso 9).",
                    evento.empleadoId(), e);
        }
    }
}
