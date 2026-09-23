package co.recuca.arranque.adaptador;

import co.recuca.compartido.evento.EmpleadoRetirado;
import co.recuca.documental.aplicacion.casodeuso.CancelarSolicitudesDeCargaPorRetiro;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/**
 * Conecta {@code EmpleadoRetirado} (M02) con la reacción de M03 (DEC-165).
 *
 * <p>Era el suscriptor que el propio evento documentaba como uno de los
 * cinco pendientes («documental cancela las cargas en curso»). {@link
 * co.recuca.arranque.adaptador.ReaccionesDeSeguridad} explica por qué esta
 * clase vive en {@code recuca-arranque} y no en M02 ni en M03.</p>
 *
 * <h2>Este método SÍ captura sus excepciones, a diferencia de {@code ReaccionesDeSeguridad}</h2>
 *
 * <p>Una carga de documento sin cancelar es un residuo subsanable, no el
 * estado inválido que es una cuenta sin deshabilitar (Arquitectura.md §4,
 * DEC-077). Dejar escapar la excepción revertiría el retiro por un fallo
 * ajeno al hecho de que la persona ya se fue; se registra y se alerta en su
 * lugar (mismo criterio que CU-017 paso 9 pide para los procesos que sí se
 * cancelan).</p>
 */
@Component
public class ReaccionesDocumentales {

    private static final Logger log = LoggerFactory.getLogger(ReaccionesDocumentales.class);

    private final CancelarSolicitudesDeCargaPorRetiro cancelar;

    public ReaccionesDocumentales(CancelarSolicitudesDeCargaPorRetiro cancelar) {
        this.cancelar = cancelar;
    }

    @EventListener
    public void alRetirarseUnEmpleado(EmpleadoRetirado evento) {
        try {
            int canceladas = cancelar.ejecutar(evento.empleadoId()).size();
            log.info("Retiro del empleado {}: {} solicitud(es) de carga de documento canceladas (RN-14)",
                    evento.empleadoId(), canceladas);
        } catch (RuntimeException e) {
            log.error("Retiro del empleado {}: fallo al cancelar sus solicitudes de carga de documento. "
                    + "El retiro se mantiene; queda un residuo subsanable (RN-14, CU-017 paso 9).",
                    evento.empleadoId(), e);
        }
    }
}
