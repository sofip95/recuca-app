package co.recuca.arranque.tareas;

import co.recuca.contratos.aplicacion.casodeuso.VerificarPeriodosDePruebaPorVencer;
import co.recuca.contratos.aplicacion.casodeuso.VerificarVencimientosDeContratos;
import co.recuca.documental.aplicacion.casodeuso.VerificarSolicitudesDeCargaAtrasadas;
import co.recuca.documental.aplicacion.casodeuso.VerificarVencimientosDocumentales;
import co.recuca.empleados.aplicacion.casodeuso.VerificarSolicitudesDeActualizacionAtrasadas;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * CU-030 (M03) y CU-037 (M04) · el disparador «ejecución programada diaria».
 *
 * <p>Primer trabajo programado del sistema (habilitado por
 * {@code @EnableScheduling} en {@link co.recuca.arranque.AplicacionRecuca}).
 * Se llamó {@code VerificacionDeVencimientosDocumentalesProgramada} mientras
 * solo existía CU-030; al construir CU-037 se renombró y se le añadió la
 * segunda llamada, en vez de crear un segundo {@code @Scheduled}: Arquitectura.md
 * dice que «un solo motor de vencimientos… sustituye a los procesos
 * programados por módulo», y esta clase es exactamente ese punto único —un
 * disparador, una llamada por módulo que tiene algo que verificar—, no dos
 * disparadores independientes que coincidan por casualidad en el mismo
 * horario.</p>
 *
 * <p>Las dos verificaciones son independientes entre sí: si una falla —algo
 * que ya sería un error no controlado, porque cada una atrapa sus propios
 * fallos por documento o por contrato (FE-02)—, la otra corre igual.</p>
 */
@Component
public class VerificacionDeVencimientosProgramada {

    private static final Logger log = LoggerFactory.getLogger(VerificacionDeVencimientosProgramada.class);

    private final VerificarVencimientosDocumentales verificarDocumentos;
    private final VerificarVencimientosDeContratos verificarContratos;
    private final VerificarPeriodosDePruebaPorVencer verificarPeriodosDePrueba;
    private final VerificarSolicitudesDeCargaAtrasadas verificarSolicitudesDeCarga;
    private final VerificarSolicitudesDeActualizacionAtrasadas verificarSolicitudesDeActualizacion;

    public VerificacionDeVencimientosProgramada(VerificarVencimientosDocumentales verificarDocumentos,
                                                VerificarVencimientosDeContratos verificarContratos,
                                                VerificarPeriodosDePruebaPorVencer verificarPeriodosDePrueba,
                                                VerificarSolicitudesDeCargaAtrasadas verificarSolicitudesDeCarga,
                                                VerificarSolicitudesDeActualizacionAtrasadas
                                                        verificarSolicitudesDeActualizacion) {
        this.verificarDocumentos = verificarDocumentos;
        this.verificarContratos = verificarContratos;
        this.verificarPeriodosDePrueba = verificarPeriodosDePrueba;
        this.verificarSolicitudesDeCarga = verificarSolicitudesDeCarga;
        this.verificarSolicitudesDeActualizacion = verificarSolicitudesDeActualizacion;
    }

    @Scheduled(cron = "${recuca.tareas-programadas.verificacion-vencimientos.cron:0 0 6 * * *}")
    public void ejecutar() {
        ejecutarDocumentos();
        ejecutarContratos();
        ejecutarPeriodosDePrueba();
        ejecutarSolicitudesDeCarga();
        ejecutarSolicitudesDeActualizacion();
    }

    private void ejecutarDocumentos() {
        log.info("CU-030 · iniciando la verificación programada de vencimientos documentales");
        try {
            VerificarVencimientosDocumentales.Resultado r =
                    verificarDocumentos.ejecutar(co.recuca.documental.aplicacion.puerto.ActorDeLaOperacion.SISTEMA);
            log.info("CU-030 · verificación completada: {} documentos evaluados, {} alertas emitidas, "
                    + "{} documentos con error", r.documentosEvaluados(), r.alertasEmitidas(), r.documentosConError());
        } catch (RuntimeException e) {
            // No debería llegar hasta aquí: VerificarVencimientosDocumentales
            // atrapa el fallo por documento (FE-02). Si aun así ocurre, se
            // registra y NO se deja que impida que CU-037 se ejecute a
            // continuación.
            log.error("CU-030 · fallo no controlado en la verificación programada", e);
        }
    }

    private void ejecutarContratos() {
        log.info("CU-037 · iniciando la verificación programada de vencimientos de contratos");
        try {
            VerificarVencimientosDeContratos.Resultado r =
                    verificarContratos.ejecutar(co.recuca.contratos.aplicacion.puerto.ActorDeLaOperacion.SISTEMA);
            log.info("CU-037 · verificación completada: {} contratos evaluados, {} alertas emitidas, "
                    + "{} contratos con error", r.contratosEvaluados(), r.alertasEmitidas(), r.contratosConError());
        } catch (RuntimeException e) {
            log.error("CU-037 · fallo no controlado en la verificación programada", e);
        }
    }

    /** Ampliación de CU-037, a pedido directo de Sofía. */
    private void ejecutarPeriodosDePrueba() {
        log.info("CU-037 ampliado · iniciando la verificación programada de periodos de prueba por vencer");
        try {
            VerificarPeriodosDePruebaPorVencer.Resultado r = verificarPeriodosDePrueba.ejecutar(
                    co.recuca.contratos.aplicacion.puerto.ActorDeLaOperacion.SISTEMA);
            log.info("CU-037 ampliado · verificación completada: {} contratos evaluados, {} alertas emitidas, "
                    + "{} contratos con error", r.contratosEvaluados(), r.alertasEmitidas(), r.contratosConError());
        } catch (RuntimeException e) {
            log.error("CU-037 ampliado · fallo no controlado en la verificación programada", e);
        }
    }

    /** Ampliación de CU-025/CU-030, a pedido directo de Sofía. */
    private void ejecutarSolicitudesDeCarga() {
        log.info("CU-025/CU-030 · iniciando la verificación programada de solicitudes de carga atrasadas");
        try {
            VerificarSolicitudesDeCargaAtrasadas.Resultado r = verificarSolicitudesDeCarga.ejecutar(
                    co.recuca.documental.aplicacion.puerto.ActorDeLaOperacion.SISTEMA);
            log.info("CU-025/CU-030 · verificación completada: {} solicitudes evaluadas, {} alertas emitidas, "
                    + "{} solicitudes con error", r.solicitudesEvaluadas(), r.alertasEmitidas(),
                    r.solicitudesConError());
        } catch (RuntimeException e) {
            log.error("CU-025/CU-030 · fallo no controlado en la verificación programada", e);
        }
    }

    /** Ampliación de CU-013/CU-030, a pedido directo de Sofía. */
    private void ejecutarSolicitudesDeActualizacion() {
        log.info("CU-013/CU-030 · iniciando la verificación programada de solicitudes de actualización atrasadas");
        try {
            VerificarSolicitudesDeActualizacionAtrasadas.Resultado r = verificarSolicitudesDeActualizacion.ejecutar(
                    co.recuca.empleados.aplicacion.puerto.ActorDeLaOperacion.SISTEMA);
            log.info("CU-013/CU-030 · verificación completada: {} solicitudes evaluadas, {} alertas emitidas, "
                    + "{} solicitudes con error", r.solicitudesEvaluadas(), r.alertasEmitidas(),
                    r.solicitudesConError());
        } catch (RuntimeException e) {
            log.error("CU-013/CU-030 · fallo no controlado en la verificación programada", e);
        }
    }
}
