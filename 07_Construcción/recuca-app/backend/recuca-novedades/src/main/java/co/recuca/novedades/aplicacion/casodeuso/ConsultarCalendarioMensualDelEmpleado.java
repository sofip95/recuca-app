package co.recuca.novedades.aplicacion.casodeuso;

import co.recuca.compartido.dominio.EmpleadoId;
import co.recuca.compartido.dominio.Reloj;
import co.recuca.novedades.aplicacion.puerto.MarcacionesDelEmpleado;
import co.recuca.novedades.aplicacion.puerto.NovedadRepositorio;
import co.recuca.novedades.dominio.NovedadDeAusentismo;

import java.time.YearMonth;
import java.util.List;

/**
 * CU-051 · Consultar calendario mensual de un empleado, y CU-052 · Navegar
 * entre meses del histórico (extensión de CU-051: el mismo método con un
 * {@code mes} distinto).
 *
 * <p>Trazabilidad: RF-TIE-01, RF-TIE-02 · RN-09 (el empleado no accede a su
 * propio historial de asistencia por esta vía — no hay ruta para EMP), RN-17
 * (descriptivo: sin meta, sin saldo, sin indicador de cumplimiento — esta
 * clase no calcula ninguno de los tres), RN-18 (las marcaciones de Hikvision
 * son informativas, y hoy siempre vienen vacías porque M07 no existe
 * todavía: FE-01 «mes sin información» es el estado real, no una
 * anomalía).</p>
 *
 * <p>Combina dos fuentes que no se cruzan en la base: las novedades son de
 * este módulo, las marcaciones son de M07 (leídas por el puerto diminuto
 * {@link MarcacionesDelEmpleado}, DEC-166). El cruce ocurre aquí, en
 * memoria, no en una consulta SQL conjunta — los dos esquemas no tienen por
 * qué conocerse.</p>
 */
public class ConsultarCalendarioMensualDelEmpleado {

    private final NovedadRepositorio novedades;
    private final MarcacionesDelEmpleado marcaciones;
    private final Reloj reloj;

    public ConsultarCalendarioMensualDelEmpleado(NovedadRepositorio novedades, MarcacionesDelEmpleado marcaciones,
                                                 Reloj reloj) {
        this.novedades = novedades;
        this.marcaciones = marcaciones;
        this.reloj = reloj;
    }

    public record Calendario(YearMonth mes, List<NovedadDeAusentismo> novedades,
                             List<MarcacionesDelEmpleado.Marcacion> marcaciones) {}

    /** CU-052 · {@code mes} nulo = el mes actual (CU-051 paso 2). */
    public Calendario ejecutar(EmpleadoId empleadoId, YearMonth mes) {
        YearMonth elMes = mes == null ? YearMonth.from(reloj.hoy()) : mes;
        List<NovedadDeAusentismo> historial = novedades.historialDe(empleadoId).stream()
                .filter(n -> seSuperponeConElMes(n, elMes))
                .toList();
        return new Calendario(elMes, historial, marcaciones.delMes(empleadoId, elMes));
    }

    private static boolean seSuperponeConElMes(NovedadDeAusentismo novedad, YearMonth mes) {
        return !novedad.fechaInicio().isAfter(mes.atEndOfMonth()) && !novedad.fechaFin().isBefore(mes.atDay(1));
    }
}
