package co.recuca.capacitaciones.aplicacion.casodeuso;

import co.recuca.capacitaciones.aplicacion.puerto.ActividadRepositorio;
import co.recuca.capacitaciones.aplicacion.puerto.ActorDeLaOperacion;
import co.recuca.capacitaciones.aplicacion.puerto.CodigosQr;
import co.recuca.capacitaciones.aplicacion.puerto.SesionRepositorio;
import co.recuca.capacitaciones.dominio.Actividad;
import co.recuca.capacitaciones.dominio.SesionDeActividad;
import co.recuca.capacitaciones.dominio.VentanaHoraria;
import co.recuca.compartido.auditoria.AccionAuditable;
import co.recuca.compartido.auditoria.Auditor;
import co.recuca.compartido.auditoria.Instantanea;
import co.recuca.compartido.dominio.GestorDeTransacciones;
import co.recuca.compartido.dominio.RecursoNoEncontrado;
import co.recuca.compartido.dominio.ReglaDeNegocioViolada;
import co.recuca.compartido.dominio.Reloj;

import java.time.LocalDate;
import java.time.LocalTime;

/**
 * La sesión: su fecha y ventana, y su QR (CU-073 · Generar código QR único).
 *
 * <p>Trazabilidad: RF-CAP-04, RF-CAP-10, RN-07, RN-19.</p>
 *
 * <h2>El QR nace al fijar la fecha</h2>
 *
 * <p>CU-073 es un «include» de CU-071 con una precondición: la sesión tiene su
 * ventana de validez definida. Como se programa por mes, la ventana concreta
 * solo existe cuando el administrador fija la fecha: ahí se genera el código
 * (pasos 1 a 4). Una sesión cuya ventana ya cerró queda como histórico, sin
 * QR (CU-071 FE-03).</p>
 *
 * <h2>Regenerar (FA-01)</h2>
 *
 * <p>Un código nuevo invalida el anterior, que se guarda aparte para poder
 * decirle a quien lo escanee que pida el vigente (CU-075 FE-02). Las
 * asistencias ya registradas no dependen del código y se conservan.</p>
 */
public class GestionarSesiones {

    private final SesionRepositorio sesiones;
    private final ActividadRepositorio actividades;
    private final CodigosQr codigos;
    private final GestorDeTransacciones transacciones;
    private final Reloj reloj;
    private final Bitacora bitacora;

    public GestionarSesiones(SesionRepositorio sesiones, ActividadRepositorio actividades, CodigosQr codigos,
                             Auditor auditor, GestorDeTransacciones transacciones, Reloj reloj) {
        this.sesiones = sesiones;
        this.actividades = actividades;
        this.codigos = codigos;
        this.transacciones = transacciones;
        this.reloj = reloj;
        this.bitacora = new Bitacora(auditor);
    }

    public record CodigoDeLaSesion(String codigo, String enlace, byte[] png) {}

    public SesionDeActividad sesion(long sesionId) {
        return sesiones.porId(sesionId).orElseThrow(() -> new RecursoNoEncontrado("La sesión no existe."));
    }

    /**
     * Fija la fecha (y, si se indica, otras horas para esta sesión) y genera
     * el QR si corresponde. Cambiar la fecha conserva el QR que ya tenía.
     */
    public SesionDeActividad fijarFecha(long sesionId, LocalDate fecha, LocalTime horaInicio, LocalTime horaFin,
                                        ActorDeLaOperacion actor) {
        return transacciones.enTransaccion(() -> {
            SesionDeActividad sesion = sesion(sesionId);
            Actividad actividad = actividades.porId(sesion.actividadId()).orElseThrow();
            VentanaHoraria horas = horaInicio == null && horaFin == null ? actividad.ventana()
                    : new VentanaHoraria(horaInicio, horaFin);
            boolean teniaQr = sesion.codigoQr() != null;
            SesionDeActividad nueva = sesion.conFecha(fecha, horas, reloj.zona(), reloj.ahora(), codigos::nuevoCodigo);
            sesiones.actualizar(nueva);

            bitacora.registrar(AccionAuditable.SESION_FECHA_DEFINIDA, "sesion_actividad", sesionId, actor, null, null,
                    Instantanea.de().con("fecha", fecha.toString())
                            .con("ventanaInicio", nueva.ventana().inicio().toString())
                            .con("ventanaFin", nueva.ventana().fin().toString()).json(),
                    "Fecha y ventana de validez de la sesión (CU-071 paso 3, RF-CAP-10)");
            if (!teniaQr && nueva.codigoQr() != null) {
                bitacora.registrar(AccionAuditable.QR_GENERADO, "sesion_actividad", sesionId, actor, null, null,
                        null, "QR único de la sesión (CU-073 pasos 1 a 4)");
            }
            return nueva;
        });
    }

    /** FA-01 · regenera el QR; si la sesión aún no tenía, lo genera. */
    public SesionDeActividad regenerarQr(long sesionId, ActorDeLaOperacion actor) {
        return transacciones.enTransaccion(() -> {
            SesionDeActividad sesion = sesion(sesionId);
            String anterior = sesion.codigoQr();
            SesionDeActividad nueva = sesion.conQrRegenerado(codigos.nuevoCodigo(), reloj.ahora());
            if (anterior != null) {
                sesiones.registrarCodigoInvalidado(anterior, sesionId, reloj.ahora(), actor.cuentaId());
            }
            sesiones.actualizar(nueva);
            bitacora.registrar(anterior == null ? AccionAuditable.QR_GENERADO : AccionAuditable.QR_REGENERADO,
                    "sesion_actividad", sesionId, actor, null, null, null,
                    anterior == null ? "QR único de la sesión (CU-073)"
                            : "QR regenerado: el anterior queda invalidado y las asistencias se conservan (CU-073 FA-01)");
            return nueva;
        });
    }

    /** El código vigente, su enlace y la imagen, para mostrarlo o imprimirlo. */
    public CodigoDeLaSesion codigo(long sesionId) {
        SesionDeActividad sesion = sesion(sesionId);
        if (!sesion.tieneQrVigente()) {
            throw new ReglaDeNegocioViolada("SESION_SIN_QR",
                    "La sesión no tiene QR: fije su fecha (o es una sesión ya realizada, que se documenta sin QR).");
        }
        String enlace = codigos.enlaceDeConfirmacion(sesion.codigoQr());
        return new CodigoDeLaSesion(sesion.codigoQr(), enlace, codigos.imagenPng(enlace));
    }

    /** CU-080 paso 2 · las observaciones de la ejecución, aparte de los archivos (FE-02). */
    public SesionDeActividad registrarObservaciones(long sesionId, String texto, ActorDeLaOperacion actor) {
        return transacciones.enTransaccion(() -> {
            SesionDeActividad nueva = sesion(sesionId).conObservaciones(texto);
            sesiones.actualizar(nueva);
            bitacora.registrar(AccionAuditable.OBSERVACIONES_REGISTRADAS, "sesion_actividad", sesionId, actor, null,
                    null, null, "Observaciones de la ejecución (CU-080, RF-CAP-07)");
            return nueva;
        });
    }
}
