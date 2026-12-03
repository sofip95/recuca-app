package co.recuca.arranque.tareas;

import co.recuca.firma.aplicacion.casodeuso.ActualizarEstadoDeSolicitudesDeFirma;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * CU-123 · el disparador "sondeo programado" (OpenSign autoalojado no expone
 * webhooks, confirmado contra su propio código fuente): cada cinco minutos
 * por defecto, bastante más seguido que la sincronización horaria de
 * Hikvision (CU-057) porque firmar es un acto interactivo y corto, no un
 * proceso por lotes.
 *
 * <p>Mismo patrón que {@link SincronizacionHikvisionProgramada}: atrapa
 * cualquier excepción no controlada para que un fallo puntual no tumbe el
 * planificador (el propio caso de uso ya atrapa el fallo de cada solicitud
 * individualmente; esto es solo el cinturón de seguridad final).</p>
 */
@Component
public class ActualizarEstadoDeSolicitudesDeFirmaProgramada {

    private static final Logger log = LoggerFactory.getLogger(ActualizarEstadoDeSolicitudesDeFirmaProgramada.class);

    private final ActualizarEstadoDeSolicitudesDeFirma actualizar;

    public ActualizarEstadoDeSolicitudesDeFirmaProgramada(ActualizarEstadoDeSolicitudesDeFirma actualizar) {
        this.actualizar = actualizar;
    }

    @Scheduled(cron = "${recuca.tareas-programadas.actualizar-firmas.cron:0 */5 * * * *}")
    public void ejecutar() {
        try {
            ActualizarEstadoDeSolicitudesDeFirma.Resultado r = actualizar.ejecutar();
            if (r.revisadas() > 0) {
                log.info("CU-123 · sondeo de firmas: {} revisadas, {} actualizadas, {} fallidas",
                        r.revisadas(), r.actualizadas(), r.fallidas());
            }
            if (r.copiasGuardadas() > 0) {
                log.info("DEC-206 · {} copia(s) del PDF firmado guardadas en Recuca", r.copiasGuardadas());
            }
            if (r.copiasPendientes() > 0) {
                log.warn("DEC-206 · {} solicitud(es) firmadas siguen sin copia del PDF firmado: el proveedor no "
                        + "lo entregó; se reintenta en la próxima vuelta", r.copiasPendientes());
            }
        } catch (RuntimeException e) {
            log.error("CU-123 · fallo no controlado en el sondeo programado de firmas", e);
        }
    }
}
