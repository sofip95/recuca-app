package co.recuca.novedades.aplicacion.casodeuso;

import co.recuca.compartido.dominio.Reloj;
import co.recuca.novedades.aplicacion.puerto.EmpleadosActivos;
import co.recuca.novedades.aplicacion.puerto.NovedadRepositorio;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Calendario general del panel de ausentismo (DEC-167) · todas las
 * novedades aprobadas del mes, con el nombre del empleado resuelto, para
 * dibujar un calendario de un solo vistazo en vez de consultarlo empleado
 * por empleado. No es un caso de uso del documento de especificación: nace
 * de un pedido directo de Sofía tras la primera revisión en navegador de
 * M05, que fusiona en una sola pantalla lo que CU-047/CU-048 (panel de
 * indicadores) y CU-051/052 (calendario por empleado) mostraban por
 * separado.
 *
 * <p>Sin auditoría: es una consulta, mismo criterio que
 * {@link ConsultarConsolidadoGeneralMensual}.</p>
 */
public class ConsultarCalendarioGeneralMensual {

    private final NovedadRepositorio novedades;
    private final EmpleadosActivos empleados;
    private final Reloj reloj;

    public ConsultarCalendarioGeneralMensual(NovedadRepositorio novedades, EmpleadosActivos empleados, Reloj reloj) {
        this.novedades = novedades;
        this.empleados = empleados;
        this.reloj = reloj;
    }

    public record NovedadDelMes(long empleadoId, String nombreEmpleado, String tipo, LocalDate fechaInicio,
                                LocalDate fechaFin, String estado) {}

    /** {@code mes} nulo = el mes actual (mismo criterio que CU-053). */
    public List<NovedadDelMes> ejecutar(YearMonth mes) {
        YearMonth elMes = mes == null ? YearMonth.from(reloj.hoy()) : mes;
        Map<Long, String> nombresPorId = empleados.listar(null, null).stream()
                .collect(Collectors.toMap(e -> e.id().valor(), EmpleadosActivos.Resumen::nombreCompleto));

        return novedades.enElMes(elMes).stream()
                .map(n -> new NovedadDelMes(
                        n.empleadoId().valor(),
                        nombresPorId.getOrDefault(n.empleadoId().valor(), "Empleado n.º " + n.empleadoId().valor()),
                        n.tipo().name(),
                        n.fechaInicio(),
                        n.fechaFin(),
                        n.estado().name()))
                .toList();
    }
}
