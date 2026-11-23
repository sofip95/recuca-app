package co.recuca.capacitaciones.aplicacion.casodeuso;

import co.recuca.capacitaciones.aplicacion.puerto.ActividadRepositorio;
import co.recuca.capacitaciones.aplicacion.puerto.ActorDeLaOperacion;
import co.recuca.capacitaciones.aplicacion.puerto.AsistenciaRepositorio;
import co.recuca.capacitaciones.aplicacion.puerto.ConvocatoriaRepositorio;
import co.recuca.capacitaciones.aplicacion.puerto.CuestionarioRepositorio;
import co.recuca.capacitaciones.aplicacion.puerto.EmpleadosParaCapacitaciones;
import co.recuca.capacitaciones.aplicacion.puerto.SesionRepositorio;
import co.recuca.capacitaciones.dominio.Actividad;
import co.recuca.capacitaciones.dominio.Asistencia;
import co.recuca.capacitaciones.dominio.EstadoDeSesion;
import co.recuca.capacitaciones.dominio.EstadoDeVentana;
import co.recuca.capacitaciones.dominio.SesionDeActividad;
import co.recuca.capacitaciones.dominio.TipoDePlan;
import co.recuca.compartido.auditoria.AccionAuditable;
import co.recuca.compartido.auditoria.Auditor;
import co.recuca.compartido.auditoria.Instantanea;
import co.recuca.compartido.dominio.EmpleadoId;
import co.recuca.compartido.dominio.GestorDeTransacciones;
import co.recuca.compartido.dominio.PeriodoLaboralId;
import co.recuca.compartido.dominio.RecursoNoEncontrado;
import co.recuca.compartido.dominio.ReglaDeNegocioViolada;
import co.recuca.compartido.dominio.Reloj;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Optional;

/**
 * CU-075 · Confirmar asistencia escaneando el QR (RF-CAP-05, RF-CAP-10).
 *
 * <p>Trazabilidad: RN-07, RN-11, RN-13, RN-19.</p>
 *
 * <h2>La identidad la aporta la sesión</h2>
 *
 * <p>Este caso de uso nunca recibe datos del empleado: recibe el
 * {@link EmpleadoId} que el servidor sacó de la sesión autenticada (DEC-089).
 * Sin eso, bastaría reenviar el correo para que un tercero confirmara por
 * otro (criterio 5). Una cuenta deshabilitada no llega hasta aquí: no puede
 * autenticarse (FE-03).</p>
 *
 * <h2>La sesión queda ejecutada (DEC-205)</h2>
 *
 * <p>La primera confirmación por QR prueba que la sesión ocurrió: la marca
 * como ejecutada para el porcentaje de CU-083. La asistencia registrada a
 * mano no lo hace; necesita la evidencia.</p>
 */
public class ConfirmarAsistenciaPorQr {

    private final SesionRepositorio sesiones;
    private final ActividadRepositorio actividades;
    private final AsistenciaRepositorio asistencias;
    private final ConvocatoriaRepositorio convocatorias;
    private final CuestionarioRepositorio cuestionarios;
    private final EmpleadosParaCapacitaciones empleados;
    private final GestorDeTransacciones transacciones;
    private final Reloj reloj;
    private final Bitacora bitacora;
    private final EstadoDeLaActividad estado;

    public ConfirmarAsistenciaPorQr(SesionRepositorio sesiones, ActividadRepositorio actividades,
                                    AsistenciaRepositorio asistencias, ConvocatoriaRepositorio convocatorias,
                                    CuestionarioRepositorio cuestionarios, EmpleadosParaCapacitaciones empleados,
                                    Auditor auditor, GestorDeTransacciones transacciones, Reloj reloj) {
        this.sesiones = sesiones;
        this.actividades = actividades;
        this.asistencias = asistencias;
        this.convocatorias = convocatorias;
        this.cuestionarios = cuestionarios;
        this.empleados = empleados;
        this.transacciones = transacciones;
        this.reloj = reloj;
        this.bitacora = new Bitacora(auditor);
        this.estado = new EstadoDeLaActividad(actividades, sesiones, reloj);
    }

    public record Consulta(long sesionId, String actividad, TipoDePlan plan, LocalDate fecha, Instant ventanaInicio,
                           Instant ventanaFin, EstadoDeVentana ventana, Optional<Asistencia> asistencia,
                           boolean tieneQuiz) {}

    public record Resultado(Asistencia asistencia, boolean yaRegistrada, boolean tieneQuiz) {}

    /** Pasos 3 y 4 · lo que la pantalla muestra antes de confirmar. */
    public Consulta consultar(String codigo, EmpleadoId empleado) {
        SesionDeActividad sesion = sesionDelCodigo(codigo);
        Actividad actividad = actividades.porId(sesion.actividadId()).orElseThrow();
        return new Consulta(sesion.id(), actividad.nombre(), actividad.plan(), sesion.fecha(),
                sesion.ventana().inicio(), sesion.ventana().fin(), sesion.ventana().estadoEn(reloj.ahora()),
                asistencias.deEmpleadoEnSesion(sesion.id(), empleado),
                cuestionarios.vigenteDeActividad(actividad.id()).isPresent());
    }

    /** Pasos 5 a 9. */
    public Resultado confirmar(String codigo, EmpleadoId empleado, ActorDeLaOperacion actor) {
        return transacciones.enTransaccion(() -> {
            SesionDeActividad sesion = sesionDelCodigo(codigo);
            Actividad actividad = actividades.porId(sesion.actividadId()).orElseThrow();
            boolean tieneQuiz = cuestionarios.vigenteDeActividad(actividad.id()).isPresent();

            // FA-02 · escanear dos veces no duplica (criterio 3).
            Optional<Asistencia> previa = asistencias.deEmpleadoEnSesion(sesion.id(), empleado);
            if (previa.isPresent()) {
                return new Resultado(previa.get(), true, tieneQuiz);
            }

            // Paso 3, FE-01 · fuera de la ventana se rechaza (criterio 2).
            EstadoDeVentana ventana = sesion.ventana().estadoEn(reloj.ahora());
            if (ventana == EstadoDeVentana.NO_INICIADA) {
                throw new ReglaDeNegocioViolada("VENTANA_NO_INICIADA",
                        "El registro de asistencia de esta sesión todavía no está abierto. Vuelva a escanear el código "
                        + "dentro de la ventana de validez.");
            }
            if (ventana == EstadoDeVentana.CERRADA) {
                throw new ReglaDeNegocioViolada("VENTANA_CERRADA",
                        "La ventana de validez de esta sesión ya cerró. Solicite al administrador el registro manual "
                        + "de su asistencia (CU-075 FE-01).");
            }

            PeriodoLaboralId periodo = empleados.periodoVigente(empleado).orElseThrow(() ->
                    new ReglaDeNegocioViolada("EMPLEADO_RETIRADO",
                            "Solo un empleado activo puede confirmar asistencia (RN-11)."));

            // FA-01 · quien no estaba convocado queda como asistente adicional.
            boolean convocado = convocatorias.convocados(sesion.id()).contains(empleado)
                    || actividades.destinatarios(actividad.id()).contains(empleado);
            Asistencia registrada = asistencias.registrar(
                    Asistencia.porQr(sesion.id(), empleado, periodo, reloj.ahora(), !convocado));

            if (sesion.estado() == EstadoDeSesion.PROGRAMADA) {
                sesiones.actualizar(sesion.ejecutada());
                estado.recalcular(actividad);
            }

            bitacora.registrar(AccionAuditable.ASISTENCIA_CONFIRMADA_POR_QR, "asistencia_actividad", registrada.id(),
                    actor, empleado, periodo,
                    Instantanea.de().con("sesionId", sesion.id()).con("adicionalAlPublico", !convocado).json(),
                    "Asistencia confirmada por QR con sesión autenticada (CU-075)");
            return new Resultado(registrada, false, tieneQuiz);
        });
    }

    /** FE-02 · un código regenerado se distingue de uno que nunca existió. */
    private SesionDeActividad sesionDelCodigo(String codigo) {
        if (codigo == null || codigo.isBlank() || codigo.length() > 64) {
            throw new RecursoNoEncontrado("El código no corresponde a ninguna sesión.");
        }
        Optional<SesionDeActividad> sesion = sesiones.porCodigoVigente(codigo);
        if (sesion.isEmpty()) {
            if (sesiones.esCodigoInvalidado(codigo)) {
                throw new ReglaDeNegocioViolada("QR_INVALIDADO",
                        "Este código ya no es válido: fue reemplazado. Solicite al administrador el código vigente "
                        + "(CU-075 FE-02).");
            }
            throw new RecursoNoEncontrado("El código no corresponde a ninguna sesión.");
        }
        if (sesion.get().estado() == EstadoDeSesion.CANCELADA) {
            throw new ReglaDeNegocioViolada("SESION_CANCELADA", "Esta sesión se quitó del plan.");
        }
        return sesion.get();
    }
}
