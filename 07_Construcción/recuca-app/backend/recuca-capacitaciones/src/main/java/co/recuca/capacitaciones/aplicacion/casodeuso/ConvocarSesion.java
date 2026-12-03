package co.recuca.capacitaciones.aplicacion.casodeuso;

import co.recuca.capacitaciones.aplicacion.puerto.ActividadRepositorio;
import co.recuca.capacitaciones.aplicacion.puerto.ActorDeLaOperacion;
import co.recuca.capacitaciones.aplicacion.puerto.AsistenciaRepositorio;
import co.recuca.capacitaciones.aplicacion.puerto.AvisosDeCapacitacion;
import co.recuca.capacitaciones.aplicacion.puerto.AvisosDeCapacitacion.DatosDeConvocatoria;
import co.recuca.capacitaciones.aplicacion.puerto.AvisosDeCapacitacion.ResultadoDeEnvio;
import co.recuca.capacitaciones.aplicacion.puerto.CodigosQr;
import co.recuca.capacitaciones.aplicacion.puerto.ConvocatoriaRepositorio;
import co.recuca.capacitaciones.aplicacion.puerto.EmpleadosParaCapacitaciones;
import co.recuca.capacitaciones.aplicacion.puerto.EmpleadosParaCapacitaciones.Empleado;
import co.recuca.capacitaciones.aplicacion.puerto.SesionRepositorio;
import co.recuca.capacitaciones.dominio.Actividad;
import co.recuca.capacitaciones.dominio.Asistencia;
import co.recuca.capacitaciones.dominio.Convocatoria;
import co.recuca.capacitaciones.dominio.EstadoDeSesion;
import co.recuca.capacitaciones.dominio.EstadoDeVentana;
import co.recuca.capacitaciones.dominio.SesionDeActividad;
import co.recuca.capacitaciones.dominio.TipoDeConvocatoria;
import co.recuca.compartido.auditoria.AccionAuditable;
import co.recuca.compartido.auditoria.Auditor;
import co.recuca.compartido.auditoria.Instantanea;
import co.recuca.compartido.dominio.EmpleadoId;
import co.recuca.compartido.dominio.RecursoNoEncontrado;
import co.recuca.compartido.dominio.ReglaDeNegocioViolada;
import co.recuca.compartido.dominio.Reloj;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * CU-074 · Enviar el QR a los destinatarios (RF-CAP-05, RF-NOT-05).
 *
 * <p>Trazabilidad: RN-07, RN-11 (no se convoca a retirados), RN-19.</p>
 *
 * <h2>Dos canales, y el resultado de cada uno por destinatario (DEC-205)</h2>
 *
 * <p>Cada destinatario recibe la notificación interna (CU-119) y un correo con
 * el QR y el enlace, al buzón de su ficha. Si el sistema no tiene servidor de
 * correo, el envío queda registrado como «no configurado» en vez de fingir que
 * salió. Un fallo con un destinatario no interrumpe a los demás (FE-02) y
 * queda identificado (criterio 3). FE-01 (destinatario sin correo) no puede
 * darse: el correo es obligatorio en la ficha.</p>
 *
 * <h2>Quiénes son los convocados (FA-03)</h2>
 *
 * <p>Se resuelven al convocar, con el cargo y el área que cada empleado tiene
 * ese día, y quedan guardados como la lista de convocados de la sesión.
 * Convocar otra vez solo envía a quienes aún no estaban convocados.</p>
 *
 * <h2>La tarea diaria (DEC-205)</h2>
 *
 * <p>Además del botón, cada mañana: convoca las sesiones de mañana que nadie
 * convocó (y las de hoy, si el día anterior no corrió), y el mismo día de la
 * sesión envía un recordatorio a los convocados que aún no registran
 * asistencia. Ninguno de los dos genera un QR nuevo.</p>
 */
public class ConvocarSesion {

    private final SesionRepositorio sesiones;
    private final ActividadRepositorio actividades;
    private final ConvocatoriaRepositorio convocatorias;
    private final AsistenciaRepositorio asistencias;
    private final EmpleadosParaCapacitaciones empleados;
    private final AvisosDeCapacitacion avisos;
    private final CodigosQr codigos;
    private final Reloj reloj;
    private final Bitacora bitacora;

    public ConvocarSesion(SesionRepositorio sesiones, ActividadRepositorio actividades,
                          ConvocatoriaRepositorio convocatorias, AsistenciaRepositorio asistencias,
                          EmpleadosParaCapacitaciones empleados, AvisosDeCapacitacion avisos, CodigosQr codigos,
                          Auditor auditor, Reloj reloj) {
        this.sesiones = sesiones;
        this.actividades = actividades;
        this.convocatorias = convocatorias;
        this.asistencias = asistencias;
        this.empleados = empleados;
        this.avisos = avisos;
        this.codigos = codigos;
        this.reloj = reloj;
        this.bitacora = new Bitacora(auditor);
    }

    public record Envio(Convocatoria convocatoria, Empleado empleado) {}

    public record ResultadoDeConvocatoria(int convocadosEnTotal, List<Envio> enviosDeEstaVez) {}

    public record ResultadoDeLaTarea(int sesionesConvocadas, int recordatorios, int sesionesConError) {}

    /** Pasos 1 a 5 y FA-02 (convocatoria anticipada): el administrador convoca cuando quiere. */
    public ResultadoDeConvocatoria convocar(long sesionId, ActorDeLaOperacion actor) {
        SesionDeActividad sesion = sesionConvocable(sesionId);
        Actividad actividad = actividades.porId(sesion.actividadId()).orElseThrow();
        return convocar(sesion, actividad, actor);
    }

    /** FA-01 · reenvía a un convocado, con el mismo QR. */
    public Envio reenviar(long sesionId, EmpleadoId empleadoId, ActorDeLaOperacion actor) {
        SesionDeActividad sesion = sesionConvocable(sesionId);
        Actividad actividad = actividades.porId(sesion.actividadId()).orElseThrow();
        if (!convocatorias.convocados(sesionId).contains(empleadoId)) {
            throw new ReglaDeNegocioViolada("NO_CONVOCADO",
                    "Ese empleado no está convocado a la sesión: convoque primero (CU-074 FA-01).");
        }
        Empleado empleado = empleados.porId(empleadoId)
                .orElseThrow(() -> new RecursoNoEncontrado("El empleado no existe."));
        if (!empleado.activo()) {
            throw new ReglaDeNegocioViolada("EMPLEADO_RETIRADO", "No se convoca a un empleado retirado (RN-11).");
        }
        Envio envio = enviar(sesion, actividad, empleado, TipoDeConvocatoria.REENVIO, actor, datos(sesion, actividad,
                TipoDeConvocatoria.REENVIO, actor));
        bitacora.registrar(AccionAuditable.CONVOCATORIA_REENVIADA, "sesion_actividad", sesionId, actor,
                empleadoId, null, resumen(List.of(envio)), "Reenvío a un destinatario, sin QR nuevo (CU-074 FA-01)");
        return envio;
    }

    /** Criterio 3 · todos los envíos de la sesión, con su resultado. */
    public List<Envio> envios(long sesionId) {
        List<Convocatoria> todas = convocatorias.deSesion(sesionId);
        Map<EmpleadoId, Empleado> nombres = empleados.porIds(todas.stream().map(Convocatoria::empleadoId).toList());
        return todas.stream().map(c -> new Envio(c, nombres.get(c.empleadoId()))).toList();
    }

    /**
     * La tarea de cada mañana (DEC-205). Una sesión que falle no detiene a
     * las demás: el error queda en la cuenta y se reintenta al día siguiente
     * mientras la ventana siga abierta.
     */
    public ResultadoDeLaTarea ejecutarProgramada() {
        LocalDate hoy = reloj.hoy();
        int convocadas = 0;
        int recordatorios = 0;
        int conError = 0;
        for (SesionDeActividad sesion : sesiones.conFechaEntre(hoy, hoy.plusDays(1))) {
            if (!admiteConvocatoria(sesion)) continue;
            try {
                Actividad actividad = actividades.porId(sesion.actividadId()).orElseThrow();
                boolean yaConvocada = convocatorias.hayDeTipo(sesion.id(), TipoDeConvocatoria.CONVOCATORIA);
                if (!yaConvocada) {
                    convocar(sesion, actividad, ActorDeLaOperacion.SISTEMA);
                    convocadas++;
                } else if (sesion.fecha().equals(hoy)
                        && !convocatorias.hayDeTipo(sesion.id(), TipoDeConvocatoria.RECORDATORIO)) {
                    recordar(sesion, actividad);
                    recordatorios++;
                }
            } catch (RuntimeException e) {
                conError++;
                bitacora.registrar(AccionAuditable.PROCESO_PROGRAMADO_FALLIDO,
                        co.recuca.compartido.auditoria.ResultadoDeLaAccion.FALLIDO, "sesion_actividad", sesion.id(),
                        ActorDeLaOperacion.SISTEMA, null, null, null,
                        "Convocatoria programada fallida (CU-074): " + (e.getMessage() == null
                                ? e.getClass().getSimpleName() : e.getMessage()));
            }
        }
        return new ResultadoDeLaTarea(convocadas, recordatorios, conError);
    }

    // ------------------------------------------------------------------

    private ResultadoDeConvocatoria convocar(SesionDeActividad sesion, Actividad actividad, ActorDeLaOperacion actor) {
        Set<EmpleadoId> yaConvocados = convocatorias.convocados(sesion.id());
        List<Empleado> nuevos = empleados.activosSegun(actividad.publico()).stream()
                .filter(e -> !yaConvocados.contains(e.id()))
                .sorted(Comparator.comparing(Empleado::nombreCompleto, String.CASE_INSENSITIVE_ORDER))
                .toList();
        if (nuevos.isEmpty() && yaConvocados.isEmpty()) {
            throw new ReglaDeNegocioViolada("SIN_DESTINATARIOS",
                    "Ningún empleado activo cumple hoy el público objetivo de la actividad.");
        }
        DatosDeConvocatoria datos = datos(sesion, actividad, TipoDeConvocatoria.CONVOCATORIA, actor);
        List<Envio> envios = new ArrayList<>();
        for (Empleado e : nuevos) {
            envios.add(enviar(sesion, actividad, e, TipoDeConvocatoria.CONVOCATORIA, actor, datos));
        }
        bitacora.registrar(AccionAuditable.CONVOCATORIA_ENVIADA, "sesion_actividad", sesion.id(), actor, null, null,
                resumen(envios),
                actor.cuentaId() == null ? "Convocatoria automática de la sesión (CU-074, DEC-205)"
                        : "Convocatoria de la sesión (CU-074 pasos 1 a 5)");
        return new ResultadoDeConvocatoria(yaConvocados.size() + nuevos.size(), envios);
    }

    private void recordar(SesionDeActividad sesion, Actividad actividad) {
        Set<EmpleadoId> conAsistencia = asistencias.deSesion(sesion.id()).stream()
                .map(Asistencia::empleadoId).collect(Collectors.toSet());
        Set<EmpleadoId> pendientes = convocatorias.convocados(sesion.id()).stream()
                .filter(id -> !conAsistencia.contains(id)).collect(Collectors.toSet());
        DatosDeConvocatoria datos = datos(sesion, actividad, TipoDeConvocatoria.RECORDATORIO,
                ActorDeLaOperacion.SISTEMA);
        List<Envio> envios = new ArrayList<>();
        for (Empleado e : empleados.porIds(pendientes).values()) {
            if (!e.activo()) continue;   // RN-11: un retirado después de convocado no recibe recordatorio
            envios.add(enviar(sesion, actividad, e, TipoDeConvocatoria.RECORDATORIO, ActorDeLaOperacion.SISTEMA, datos));
        }
        bitacora.registrar(AccionAuditable.RECORDATORIO_ENVIADO, "sesion_actividad", sesion.id(),
                ActorDeLaOperacion.SISTEMA, null, null, resumen(envios),
                "Recordatorio del día de la sesión a quienes aún no registran asistencia (DEC-205)");
    }

    private Envio enviar(SesionDeActividad sesion, Actividad actividad, Empleado empleado, TipoDeConvocatoria tipo,
                         ActorDeLaOperacion actor, DatosDeConvocatoria datos) {
        ResultadoDeEnvio r = avisos.convocar(empleado, datos);
        Convocatoria guardada = convocatorias.registrar(new Convocatoria(null, sesion.id(), empleado.id(), tipo,
                r.notificacion(), r.correo(), r.detalle(), reloj.ahora(), actor.cuentaId()));
        return new Envio(guardada, empleado);
    }

    private DatosDeConvocatoria datos(SesionDeActividad sesion, Actividad actividad, TipoDeConvocatoria tipo,
                                      ActorDeLaOperacion actor) {
        String enlace = codigos.enlaceDeConfirmacion(sesion.codigoQr());
        return new DatosDeConvocatoria(tipo, sesion.id(), actividad.nombre(), sesion.fecha(),
                sesion.ventana().inicio(), sesion.ventana().fin(), enlace, codigos.imagenPng(enlace), actor);
    }

    private SesionDeActividad sesionConvocable(long sesionId) {
        SesionDeActividad sesion = sesiones.porId(sesionId)
                .orElseThrow(() -> new RecursoNoEncontrado("La sesión no existe."));
        if (!admiteConvocatoria(sesion)) {
            throw new ReglaDeNegocioViolada("SESION_NO_CONVOCABLE",
                    "Solo se convoca una sesión con fecha, QR vigente y ventana de validez aún abierta. Una sesión ya "
                    + "realizada se documenta sin QR ni notificaciones (CU-071 FE-03).");
        }
        return sesion;
    }

    private boolean admiteConvocatoria(SesionDeActividad s) {
        return s.estado() != EstadoDeSesion.CANCELADA && s.tieneQrVigente() && s.ventana() != null
                && s.ventana().estadoEn(reloj.ahora()) != EstadoDeVentana.CERRADA;
    }

    private static String resumen(List<Envio> envios) {
        long sinCorreo = envios.stream().filter(e -> e.convocatoria().correoNoEnviado()).count();
        return Instantanea.de()
                .con("destinatarios", envios.size())
                .con("correoNoEnviado", sinCorreo)
                .con("empleados", envios.stream().map(e -> String.valueOf(e.empleado().id().valor()))
                        .collect(Collectors.joining(",")))
                .json();
    }
}
