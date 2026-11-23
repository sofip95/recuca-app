package co.recuca.capacitaciones.aplicacion.casodeuso;

import co.recuca.capacitaciones.aplicacion.puerto.ActividadRepositorio;
import co.recuca.capacitaciones.aplicacion.puerto.ActorDeLaOperacion;
import co.recuca.capacitaciones.aplicacion.puerto.AsistenciaRepositorio;
import co.recuca.capacitaciones.aplicacion.puerto.ConvocatoriaRepositorio;
import co.recuca.capacitaciones.aplicacion.puerto.EmpleadosParaCapacitaciones;
import co.recuca.capacitaciones.aplicacion.puerto.EmpleadosParaCapacitaciones.Empleado;
import co.recuca.capacitaciones.aplicacion.puerto.SesionRepositorio;
import co.recuca.capacitaciones.dominio.Asistencia;
import co.recuca.capacitaciones.dominio.EstadoDeSesion;
import co.recuca.capacitaciones.dominio.SesionDeActividad;
import co.recuca.compartido.auditoria.AccionAuditable;
import co.recuca.compartido.auditoria.Auditor;
import co.recuca.compartido.auditoria.Instantanea;
import co.recuca.compartido.dominio.EmpleadoId;
import co.recuca.compartido.dominio.GestorDeTransacciones;
import co.recuca.compartido.dominio.PeriodoLaboralId;
import co.recuca.compartido.dominio.RecursoNoEncontrado;
import co.recuca.compartido.dominio.ReglaDeNegocioViolada;
import co.recuca.compartido.dominio.Reloj;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * CU-079 · Registrar asistencia manualmente (RF-CAP-11).
 *
 * <p>Trazabilidad: RN-07, RN-11, RN-19.</p>
 *
 * <p>Queda identificada como manual y con el administrador que la registró
 * (criterio 1). Se admite fuera de la ventana de validez (FA-02): esa
 * restricción es del empleado. FA-01, varios a la vez: cada empleado tiene su
 * propio resultado y uno rechazado no detiene a los demás. No marca la sesión
 * como ejecutada: para eso hace falta la evidencia (DEC-205).</p>
 */
public class RegistrarAsistenciaManual {

    private final SesionRepositorio sesiones;
    private final ActividadRepositorio actividades;
    private final AsistenciaRepositorio asistencias;
    private final ConvocatoriaRepositorio convocatorias;
    private final EmpleadosParaCapacitaciones empleados;
    private final GestorDeTransacciones transacciones;
    private final Reloj reloj;
    private final Bitacora bitacora;

    public RegistrarAsistenciaManual(SesionRepositorio sesiones, ActividadRepositorio actividades,
                                     AsistenciaRepositorio asistencias, ConvocatoriaRepositorio convocatorias,
                                     EmpleadosParaCapacitaciones empleados, Auditor auditor,
                                     GestorDeTransacciones transacciones, Reloj reloj) {
        this.sesiones = sesiones;
        this.actividades = actividades;
        this.asistencias = asistencias;
        this.convocatorias = convocatorias;
        this.empleados = empleados;
        this.transacciones = transacciones;
        this.reloj = reloj;
        this.bitacora = new Bitacora(auditor);
    }

    public enum Desenlace { REGISTRADA, YA_REGISTRADA, EMPLEADO_RETIRADO, NO_EXISTE }

    public record ResultadoPorEmpleado(EmpleadoId empleadoId, String nombre, Desenlace desenlace,
                                       Asistencia asistencia) {}

    public List<ResultadoPorEmpleado> registrar(long sesionId, List<EmpleadoId> empleadosIds, String motivo,
                                                ActorDeLaOperacion actor) {
        SesionDeActividad sesion = sesiones.porId(sesionId)
                .orElseThrow(() -> new RecursoNoEncontrado("La sesión no existe."));
        if (sesion.estado() == EstadoDeSesion.CANCELADA) {
            throw new ReglaDeNegocioViolada("SESION_CANCELADA", "Esta sesión se quitó del plan.");
        }
        if (empleadosIds == null || empleadosIds.isEmpty()) {
            throw new ReglaDeNegocioViolada("SIN_EMPLEADOS", "Seleccione al menos un empleado.");
        }
        Set<EmpleadoId> previstos = new LinkedHashSet<>(convocatorias.convocados(sesionId));
        previstos.addAll(actividades.destinatarios(sesion.actividadId()));

        List<ResultadoPorEmpleado> resultados = new ArrayList<>();
        for (EmpleadoId id : new LinkedHashSet<>(empleadosIds)) {
            resultados.add(transacciones.enTransaccion(() -> uno(sesion, id, previstos, motivo, actor)));
        }
        return resultados;
    }

    private ResultadoPorEmpleado uno(SesionDeActividad sesion, EmpleadoId id, Set<EmpleadoId> previstos,
                                     String motivo, ActorDeLaOperacion actor) {
        Optional<Empleado> empleado = empleados.porId(id);
        if (empleado.isEmpty()) return new ResultadoPorEmpleado(id, null, Desenlace.NO_EXISTE, null);
        String nombre = empleado.get().nombreCompleto();

        // FE-01 · no se duplica (criterio 3).
        Optional<Asistencia> previa = asistencias.deEmpleadoEnSesion(sesion.id(), id);
        if (previa.isPresent()) return new ResultadoPorEmpleado(id, nombre, Desenlace.YA_REGISTRADA, previa.get());

        // FE-02 · no sobre un retirado (RN-11).
        Optional<PeriodoLaboralId> periodo = empleados.periodoVigente(id);
        if (!empleado.get().activo() || periodo.isEmpty()) {
            return new ResultadoPorEmpleado(id, nombre, Desenlace.EMPLEADO_RETIRADO, null);
        }
        boolean adicional = !previstos.contains(id);
        Asistencia registrada = asistencias.registrar(Asistencia.manual(sesion.id(), id, periodo.get(),
                reloj.ahora(), adicional, actor.cuentaId(), motivo));
        bitacora.registrar(AccionAuditable.ASISTENCIA_REGISTRADA_MANUALMENTE, "asistencia_actividad", registrada.id(),
                actor, id, periodo.get(),
                Instantanea.de().con("sesionId", sesion.id()).con("adicionalAlPublico", adicional)
                        .con("motivo", registrada.motivoRegistroManual()).json(),
                "Asistencia registrada manualmente por el administrador (CU-079)");
        return new ResultadoPorEmpleado(id, nombre, Desenlace.REGISTRADA, registrada);
    }
}
