package co.recuca.capacitaciones.aplicacion.casodeuso;

import co.recuca.capacitaciones.aplicacion.puerto.ActividadRepositorio;
import co.recuca.capacitaciones.aplicacion.puerto.ActorDeLaOperacion;
import co.recuca.capacitaciones.aplicacion.puerto.SesionRepositorio;
import co.recuca.capacitaciones.dominio.Actividad;
import co.recuca.capacitaciones.dominio.EjecucionDelPlan;
import co.recuca.capacitaciones.dominio.EjecucionDelPlan.Periodo;
import co.recuca.capacitaciones.dominio.SesionDeActividad;
import co.recuca.capacitaciones.dominio.SituacionDeSesion;
import co.recuca.capacitaciones.dominio.TipoDePlan;
import co.recuca.compartido.auditoria.AccionAuditable;
import co.recuca.compartido.auditoria.Auditor;
import co.recuca.compartido.auditoria.Instantanea;
import co.recuca.compartido.dominio.Reloj;

import java.time.YearMonth;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * CU-083 · Consultar el porcentaje de ejecución del plan (RF-CAP-03), y la
 * verificación diaria que mantiene al día el estado de las actividades
 * (VENCIDA_SIN_EJECUTAR, criterio 4).
 *
 * <p>Qué cuenta como ejecución está en {@link EjecucionDelPlan} (DEC-205).
 * Cada plan calcula por separado (criterio 2). FA-02 (exportar) no se
 * construye: era CU-118-A (DEC-204).</p>
 */
public class ConsultarEjecucionDelPlan {

    private final ActividadRepositorio actividades;
    private final SesionRepositorio sesiones;
    private final Reloj reloj;
    private final Bitacora bitacora;
    private final EstadoDeLaActividad estado;

    public ConsultarEjecucionDelPlan(ActividadRepositorio actividades, SesionRepositorio sesiones, Auditor auditor,
                                     Reloj reloj) {
        this.actividades = actividades;
        this.sesiones = sesiones;
        this.reloj = reloj;
        this.bitacora = new Bitacora(auditor);
        this.estado = new EstadoDeLaActividad(actividades, sesiones, reloj);
    }

    /** Paso 3 y 4 · cada sesión del periodo con su situación, para abrir el detalle de cualquier grupo. */
    public record SesionDelPlan(Actividad actividad, SesionDeActividad sesion, SituacionDeSesion situacion) {}

    public record Ejecucion(TipoDePlan plan, Periodo periodo, EjecucionDelPlan indicador,
                            List<SesionDelPlan> sesiones) {}

    public record ResultadoDeLaVerificacion(int actividadesEvaluadas, int cambiaronDeEstado) {}

    public Ejecucion consultar(TipoDePlan plan, Periodo periodo) {
        YearMonth actual = YearMonth.from(reloj.hoy());
        List<SesionDeActividad> delPlan = sesiones.delPlan(plan, periodo.anio());
        Map<Long, Actividad> porId = actividades.delPlan(plan, periodo.anio()).stream()
                .collect(Collectors.toMap(Actividad::id, Function.identity()));
        List<SesionDelPlan> detalle = delPlan.stream()
                .filter(periodo::contiene)
                .filter(s -> s.situacionEn(actual) != SituacionDeSesion.CANCELADA)
                .map(s -> new SesionDelPlan(porId.get(s.actividadId()), s, s.situacionEn(actual)))
                .sorted(Comparator.comparingInt((SesionDelPlan x) -> x.sesion().mes())
                        .thenComparing(x -> x.actividad().nombre(), String.CASE_INSENSITIVE_ORDER))
                .toList();
        return new Ejecucion(plan, periodo, EjecucionDelPlan.calcular(delPlan, periodo, actual), detalle);
    }

    /** La tarea diaria · recalcula el estado de las actividades no ejecutadas. */
    public ResultadoDeLaVerificacion verificar(ActorDeLaOperacion actor) {
        List<Actividad> pendientes = actividades.noEjecutadas();
        int cambiaron = 0;
        for (Actividad a : pendientes) {
            if (estado.recalcular(a)) cambiaron++;
        }
        bitacora.registrar(AccionAuditable.VERIFICACION_DE_EJECUCION_EJECUTADA, "actividad", null, actor, null, null,
                Instantanea.de().con("evaluadas", pendientes.size()).con("cambiaronDeEstado", cambiaron).json(),
                "Verificación del estado de ejecución de las actividades (CU-083 criterio 4)");
        return new ResultadoDeLaVerificacion(pendientes.size(), cambiaron);
    }
}
