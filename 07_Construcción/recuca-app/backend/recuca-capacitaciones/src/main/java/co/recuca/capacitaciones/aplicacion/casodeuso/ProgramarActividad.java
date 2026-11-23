package co.recuca.capacitaciones.aplicacion.casodeuso;

import co.recuca.capacitaciones.aplicacion.puerto.ActividadRepositorio;
import co.recuca.capacitaciones.aplicacion.puerto.ActorDeLaOperacion;
import co.recuca.capacitaciones.aplicacion.puerto.AsistenciaRepositorio;
import co.recuca.capacitaciones.aplicacion.puerto.ConvocatoriaRepositorio;
import co.recuca.capacitaciones.aplicacion.puerto.EmpleadosParaCapacitaciones;
import co.recuca.capacitaciones.aplicacion.puerto.EmpleadosParaCapacitaciones.Empleado;
import co.recuca.capacitaciones.aplicacion.puerto.EvidenciaRepositorio;
import co.recuca.capacitaciones.aplicacion.puerto.SesionRepositorio;
import co.recuca.capacitaciones.dominio.Actividad;
import co.recuca.capacitaciones.dominio.EstadoDeSesion;
import co.recuca.capacitaciones.dominio.PublicoObjetivo;
import co.recuca.capacitaciones.dominio.SesionDeActividad;
import co.recuca.capacitaciones.dominio.TipoDeConvocatoria;
import co.recuca.capacitaciones.dominio.TipoDePlan;
import co.recuca.capacitaciones.dominio.VentanaHoraria;
import co.recuca.compartido.auditoria.AccionAuditable;
import co.recuca.compartido.auditoria.Auditor;
import co.recuca.compartido.auditoria.Instantanea;
import co.recuca.compartido.dominio.GestorDeTransacciones;
import co.recuca.compartido.dominio.RecursoNoEncontrado;
import co.recuca.compartido.dominio.ReglaDeNegocioViolada;
import co.recuca.compartido.dominio.Reloj;

import java.time.LocalTime;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * CU-071 · Programar actividad o capacitación, y su FA-02 (reprogramar).
 *
 * <p>Trazabilidad: RF-CAP-01, RF-CAP-10, RF-SST-02, RN-07, RN-11, RN-19.</p>
 *
 * <h2>Una sesión por mes (FA-01)</h2>
 *
 * <p>Cada mes marcado crea una sesión con su propio QR y su propio registro
 * de asistencia. El QR no nace aquí: nace cuando el administrador fija la
 * fecha de la sesión, porque necesita la ventana de validez concreta
 * (CU-073, precondición).</p>
 *
 * <h2>Meses anteriores al actual (FE-03)</h2>
 *
 * <p>Se admiten para documentar el histórico. Esas sesiones nunca tendrán QR
 * ni convocatoria; se documentan con evidencias y asistencia manual. Mientras
 * no tengan evidencias cuentan como vencidas sin ejecutar (CU-083), que es lo
 * que son.</p>
 */
public class ProgramarActividad {

    private final ActividadRepositorio actividades;
    private final SesionRepositorio sesiones;
    private final AsistenciaRepositorio asistencias;
    private final EvidenciaRepositorio evidencias;
    private final ConvocatoriaRepositorio convocatorias;
    private final EmpleadosParaCapacitaciones empleados;
    private final GestorDeTransacciones transacciones;
    private final Reloj reloj;
    private final Bitacora bitacora;
    private final EstadoDeLaActividad estado;

    public ProgramarActividad(ActividadRepositorio actividades, SesionRepositorio sesiones,
                              AsistenciaRepositorio asistencias, EvidenciaRepositorio evidencias,
                              ConvocatoriaRepositorio convocatorias, EmpleadosParaCapacitaciones empleados,
                              Auditor auditor, GestorDeTransacciones transacciones, Reloj reloj) {
        this.actividades = actividades;
        this.sesiones = sesiones;
        this.asistencias = asistencias;
        this.evidencias = evidencias;
        this.convocatorias = convocatorias;
        this.empleados = empleados;
        this.transacciones = transacciones;
        this.reloj = reloj;
        this.bitacora = new Bitacora(auditor);
        this.estado = new EstadoDeLaActividad(actividades, sesiones, reloj);
    }

    public record Peticion(String nombre, String descripcion, TipoDePlan plan, int anio, PublicoObjetivo publico,
                           Set<Integer> meses, LocalTime horaInicio, LocalTime horaFin) {}

    public record Resultado(Actividad actividad, List<SesionDeActividad> sesiones, int destinatarios,
                            List<Integer> mesesHistoricos) {}

    /** CU-071 paso 6, FE-01 · a quiénes alcanzaría el público, antes de crear. */
    public List<Empleado> vistaPrevia(PublicoObjetivo publico) {
        return empleados.activosSegun(publico);
    }

    public Resultado programar(Peticion p, ActorDeLaOperacion actor) {
        VentanaHoraria ventana = new VentanaHoraria(p.horaInicio(), p.horaFin());   // FE-02
        Set<Integer> meses = validarMeses(p.meses());
        Actividad nueva = Actividad.programar(p.nombre(), p.descripcion(), p.plan(), p.anio(), p.publico(), ventana,
                reloj.ahora());

        // Paso 6 · solo empleados activos (RN-11). FE-01: sin destinatarios, no se crea.
        List<Empleado> destinatarios = empleados.activosSegun(p.publico());
        if (destinatarios.isEmpty()) {
            throw new ReglaDeNegocioViolada("SIN_DESTINATARIOS",
                    "Ningún empleado activo cumple el criterio de público objetivo. Revíselo antes de crear la "
                    + "actividad (CU-071 FE-01).");
        }
        YearMonth actual = YearMonth.from(reloj.hoy());
        List<Integer> historicos = meses.stream().filter(m -> YearMonth.of(p.anio(), m).isBefore(actual)).toList();

        return transacciones.enTransaccion(() -> {
            Actividad guardada = actividades.crear(nueva,
                    destinatarios.stream().map(Empleado::id).collect(Collectors.toSet()));
            List<SesionDeActividad> creadas = new ArrayList<>();
            for (int mes : meses) {
                creadas.add(sesiones.crear(SesionDeActividad.programada(guardada.id(), guardada.anio(), mes)));
            }
            estado.recalcular(guardada);
            Actividad conEstado = actividades.porId(guardada.id()).orElseThrow();

            bitacora.registrar(AccionAuditable.ACTIVIDAD_PROGRAMADA, "actividad", guardada.id(), actor, null, null,
                    Instantanea.de()
                            .con("nombre", guardada.nombre())
                            .con("plan", guardada.plan().name())
                            .con("anio", guardada.anio())
                            .con("meses", meses.toString())
                            .con("publico", guardada.publico().tipo().name())
                            .con("destinatarios", destinatarios.size())
                            .con("ventana", ventana.inicio() + "-" + ventana.fin())
                            .json(),
                    historicos.isEmpty() ? "Programación de una actividad (CU-071)"
                            : "Programación con meses anteriores al actual, sin QR ni notificaciones (CU-071 FE-03)");
            return new Resultado(conEstado, creadas, destinatarios.size(), historicos);
        });
    }

    /**
     * FA-02 · cambia los meses de la actividad. Los meses que se quitan
     * cancelan su sesión, que se conserva (RN-19); una sesión ejecutada, o
     * con asistencias, evidencias o convocatoria, no se quita: conserva su
     * fecha y sus registros. Los meses que se agregan crean su sesión, o
     * reactivan la que se había cancelado.
     */
    public Resultado reprogramar(long actividadId, Set<Integer> mesesNuevos, ActorDeLaOperacion actor) {
        Set<Integer> meses = validarMeses(mesesNuevos);
        return transacciones.enTransaccion(() -> {
            Actividad actividad = actividades.porId(actividadId)
                    .orElseThrow(() -> new RecursoNoEncontrado("La actividad no existe."));
            List<SesionDeActividad> existentes = sesiones.deActividad(actividadId);
            Map<Integer, SesionDeActividad> porMes = existentes.stream()
                    .collect(Collectors.toMap(SesionDeActividad::mes, Function.identity()));
            Set<Integer> anteriores = existentes.stream().filter(s -> s.estado() != EstadoDeSesion.CANCELADA)
                    .map(SesionDeActividad::mes).collect(Collectors.toCollection(TreeSet::new));

            for (SesionDeActividad s : existentes) {
                if (s.estado() == EstadoDeSesion.CANCELADA || meses.contains(s.mes())) continue;
                long id = s.id();
                if (s.estado() == EstadoDeSesion.EJECUTADA || asistencias.hayAsistencias(id)
                        || !evidencias.deSesion(id, true).isEmpty()
                        || convocatorias.hayDeTipo(id, TipoDeConvocatoria.CONVOCATORIA)) {
                    throw new ReglaDeNegocioViolada("SESION_CON_REGISTROS",
                            "La sesión de " + s.periodo() + " ya tiene convocatoria, asistencias o evidencias: "
                            + "conserva su fecha y sus registros y no puede quitarse (CU-071 FA-02).");
                }
                sesiones.actualizar(s.cancelada());
            }
            for (int mes : meses) {
                SesionDeActividad s = porMes.get(mes);
                if (s == null) {
                    sesiones.crear(SesionDeActividad.programada(actividadId, actividad.anio(), mes));
                } else if (s.estado() == EstadoDeSesion.CANCELADA) {
                    sesiones.actualizar(s.reactivada());
                }
            }
            estado.recalcular(actividad);

            bitacora.registrar(AccionAuditable.ACTIVIDAD_REPROGRAMADA, "actividad", actividadId, actor, null, null,
                    Instantanea.de().con("mesesAnteriores", anteriores.toString())
                            .con("mesesNuevos", meses.toString()).json(),
                    "Reprogramación de los meses de la actividad (CU-071 FA-02)");
            List<SesionDeActividad> resultantes = sesiones.deActividad(actividadId);
            return new Resultado(actividades.porId(actividadId).orElseThrow(), resultantes,
                    actividades.destinatarios(actividadId).size(), List.of());
        });
    }

    private static Set<Integer> validarMeses(Set<Integer> meses) {
        if (meses == null || meses.isEmpty()) {
            throw new ReglaDeNegocioViolada("SIN_MESES", "Marque al menos un mes programado (RF-CAP-01).");
        }
        for (Integer m : meses) {
            if (m == null || m < 1 || m > 12) {
                throw new ReglaDeNegocioViolada("MES_INVALIDO", "Los meses programados van de 1 a 12.");
            }
        }
        return new TreeSet<>(meses);
    }
}
