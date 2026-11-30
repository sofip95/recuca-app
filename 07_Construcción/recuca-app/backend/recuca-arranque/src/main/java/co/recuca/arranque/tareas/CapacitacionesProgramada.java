package co.recuca.arranque.tareas;

import co.recuca.capacitaciones.aplicacion.casodeuso.ConsultarEjecucionDelPlan;
import co.recuca.capacitaciones.aplicacion.casodeuso.ConvocarSesion;
import co.recuca.capacitaciones.aplicacion.casodeuso.GestionarInducciones;
import co.recuca.capacitaciones.aplicacion.puerto.ActorDeLaOperacion;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * M09 · la tarea de cada mañana (DEC-205), a las 6 a. m. como la de
 * vencimientos:
 *
 * <ol>
 *   <li>CU-074 · convoca las sesiones de mañana que nadie convocó (y las de
 *       hoy, si ayer no corrió), y el día de la sesión envía un recordatorio a
 *       los convocados que aún no registran asistencia;</li>
 *   <li>CU-083 · recalcula el estado de las actividades (vencidas sin
 *       ejecutar, criterio 4);</li>
 *   <li>CU-082 · avisa las inducciones pendientes, una vez por periodo.</li>
 * </ol>
 *
 * <p>Si el backend está apagado a esa hora, ese día no corre; la siguiente
 * ejecución recoge lo pendiente mientras la ventana de la sesión siga abierta.
 * Cada parte va por separado: un fallo en una no impide las otras. La escotilla
 * {@code POST /api/capacitaciones/verificaciones} la ejecuta a mano.</p>
 */
@Component
public class CapacitacionesProgramada {

    private static final Logger log = LoggerFactory.getLogger(CapacitacionesProgramada.class);

    private final ConvocarSesion convocar;
    private final ConsultarEjecucionDelPlan ejecucion;
    private final GestionarInducciones inducciones;

    public CapacitacionesProgramada(ConvocarSesion convocar, ConsultarEjecucionDelPlan ejecucion,
                                    GestionarInducciones inducciones) {
        this.convocar = convocar;
        this.ejecucion = ejecucion;
        this.inducciones = inducciones;
    }

    public record Resumen(int sesionesConvocadas, int recordatorios, int sesionesConError, int actividadesEvaluadas,
                          int actividadesQueCambiaron, int induccionesAvisadas) {}

    @Scheduled(cron = "${recuca.tareas-programadas.capacitaciones.cron:0 0 6 * * *}")
    public void programada() {
        ejecutar(ActorDeLaOperacion.SISTEMA);
    }

    public Resumen ejecutar(ActorDeLaOperacion actor) {
        int convocadas = 0, recordatorios = 0, conError = 0, evaluadas = 0, cambiaron = 0, avisadas = 0;
        try {
            ConvocarSesion.ResultadoDeLaTarea r = convocar.ejecutarProgramada();
            convocadas = r.sesionesConvocadas();
            recordatorios = r.recordatorios();
            conError = r.sesionesConError();
            log.info("CU-074 · convocatoria programada: {} sesiones convocadas, {} recordatorios, {} con error",
                    convocadas, recordatorios, conError);
        } catch (RuntimeException e) {
            log.error("CU-074 · fallo no controlado en la convocatoria programada", e);
        }
        try {
            ConsultarEjecucionDelPlan.ResultadoDeLaVerificacion r = ejecucion.verificar(actor);
            evaluadas = r.actividadesEvaluadas();
            cambiaron = r.cambiaronDeEstado();
            log.info("CU-083 · verificación de ejecución: {} actividades evaluadas, {} cambiaron de estado",
                    evaluadas, cambiaron);
        } catch (RuntimeException e) {
            log.error("CU-083 · fallo no controlado en la verificación de ejecución", e);
        }
        try {
            avisadas = inducciones.avisarPendientes();
            log.info("CU-082 · {} avisos de inducción pendiente", avisadas);
        } catch (RuntimeException e) {
            log.error("CU-082 · fallo no controlado en los avisos de inducción", e);
        }
        return new Resumen(convocadas, recordatorios, conError, evaluadas, cambiaron, avisadas);
    }
}
