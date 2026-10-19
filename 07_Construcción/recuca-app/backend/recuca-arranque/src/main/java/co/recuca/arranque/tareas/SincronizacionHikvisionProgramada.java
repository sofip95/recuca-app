package co.recuca.arranque.tareas;

import co.recuca.asistencia.aplicacion.casodeuso.SincronizarMarcacionesDesdeHikvision;
import co.recuca.asistencia.aplicacion.puerto.NotificadorDeAsistencia;
import co.recuca.compartido.dominio.ReglaDeNegocioViolada;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * CU-057 · el disparador «ejecución programada cada hora» (RF-ASI-01, DEC-172:
 * «sondeo programado, cada hora», sin conexión persistente ni push del
 * dispositivo).
 *
 * <p>{@code desde}/{@code hasta} nulos: usa la marca de la última
 * sincronización exitosa como inicio y el instante actual como fin, igual
 * que {@link SincronizarMarcacionesDesdeHikvision#ejecutar} exige para
 * cualquier disparo que no sea el primero (CU-057, sin marca previa se
 * rechaza). La primera sincronización la hace la escotilla operativa manual
 * ({@code SincronizacionHikvisionControlador}, FA-01) con un rango
 * explícito; a partir de ahí este trabajo la mantiene al día solo.</p>
 */
@Component
public class SincronizacionHikvisionProgramada {

    private static final Logger log = LoggerFactory.getLogger(SincronizacionHikvisionProgramada.class);

    private final SincronizarMarcacionesDesdeHikvision sincronizar;
    private final NotificadorDeAsistencia notificador;

    public SincronizacionHikvisionProgramada(SincronizarMarcacionesDesdeHikvision sincronizar,
                                             NotificadorDeAsistencia notificador) {
        this.sincronizar = sincronizar;
        this.notificador = notificador;
    }

    @Scheduled(cron = "${recuca.tareas-programadas.sincronizacion-hikvision.cron:0 0 * * * *}")
    public void ejecutar() {
        log.info("CU-057 · iniciando la sincronización programada de marcaciones desde Hikvision");
        try {
            SincronizarMarcacionesDesdeHikvision.Resultado r = sincronizar.ejecutar(null, null, false);
            log.info("CU-057 · sincronización {}: {} recibidos, {} incorporados, {} descartados, {} no resueltos{}",
                    r.resultado(), r.recibidos(), r.incorporados(), r.descartados(), r.noResueltos(),
                    r.detalleFallo() != null ? " · " + r.detalleFallo() : "");
        } catch (ReglaDeNegocioViolada e) {
            // Sin marca previa (nunca se corrió la primera sincronización manual, FA-01):
            // no hay rango que inferir, y no es un fallo del dispositivo ni de la red. Se
            // repite en cada disparo siguiente hasta que alguien corra la escotilla manual,
            // así que se notifica igual que un fallo de autenticación (hallazgo de revisión),
            // no solo se deja en el log de la tarea.
            String detalle = e.getMessage();
            log.warn("CU-057 · sin ejecución previa exitosa; corra la sincronización manual "
                    + "(POST /api/asistencia/sincronizacion) con un rango explícito antes de que esta tarea "
                    + "pueda mantenerla al día: {}", detalle);
            notificador.sinSincronizacionPrevia(detalle);
        } catch (RuntimeException e) {
            // No debería llegar hasta aquí: SincronizarMarcacionesDesdeHikvision atrapa
            // FE-01/FE-02 y devuelve "FALLIDA" en vez de propagar. Si aun así ocurre, se
            // registra y no se deja que tumbe el planificador.
            log.error("CU-057 · fallo no controlado en la sincronización programada", e);
        }
    }
}
