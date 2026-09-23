package co.recuca.arranque.tareas;

import co.recuca.documental.aplicacion.casodeuso.VerificarVencimientosDocumentales;
import co.recuca.documental.aplicacion.puerto.ActorDeLaOperacion;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * CU-030 · el disparador «ejecución programada diaria».
 *
 * <p>Primer trabajo programado del sistema: es el único punto donde
 * {@code @Scheduled} aparece hoy (habilitado por {@code @EnableScheduling}
 * en {@link co.recuca.arranque.AplicacionRecuca}).</p>
 *
 * <h2>«Un solo motor de vencimientos», y por qué esta clase no lo es todavía</h2>
 *
 * <p>Arquitectura.md dice que el motor de vencimientos es único, parametrizado
 * por tipo de objeto, «sustituye a los procesos programados por módulo». Ese
 * motor ya existe y es compartido: {@code compartido.aviso_vencimiento_emitido}
 * y el puerto {@code RegistroDeAvisosDeVencimiento} que lo gobierna, usados
 * igual por cualquier contexto que verifique vencimientos. Lo que todavía no
 * existe es un SEGUNDO módulo que verificar: M04 (CU-037, vencimiento de
 * contratos) no está construido. Esta clase llama hoy solo a
 * {@link VerificarVencimientosDocumentales} porque es lo único que hay que
 * llamar; el día que CU-037 exista, se añade su propia llamada aquí mismo —un
 * solo disparador programado, uno por módulo verificado dentro de él, no uno
 * por módulo a nivel de {@code @Scheduled}.</p>
 */
@Component
public class VerificacionDeVencimientosDocumentalesProgramada {

    private static final Logger log = LoggerFactory.getLogger(VerificacionDeVencimientosDocumentalesProgramada.class);

    private final VerificarVencimientosDocumentales verificar;

    public VerificacionDeVencimientosDocumentalesProgramada(VerificarVencimientosDocumentales verificar) {
        this.verificar = verificar;
    }

    /**
     * 6:00 a. m., hora del servidor, todos los días. Configurable porque no
     * hay ningún requisito que fije la hora exacta —solo «diaria»— y
     * moverla no debe exigir una nueva compilación.
     */
    @Scheduled(cron = "${recuca.tareas-programadas.verificacion-vencimientos.cron:0 0 6 * * *}")
    public void ejecutar() {
        log.info("CU-030 · iniciando la verificación programada de vencimientos documentales");
        VerificarVencimientosDocumentales.Resultado r = verificar.ejecutar(ActorDeLaOperacion.SISTEMA);
        log.info("CU-030 · verificación completada: {} documentos evaluados, {} alertas emitidas, "
                + "{} documentos con error", r.documentosEvaluados(), r.alertasEmitidas(), r.documentosConError());
    }
}
