package co.recuca.novedades.aplicacion.casodeuso;

import co.recuca.compartido.dominio.Reloj;
import co.recuca.novedades.aplicacion.puerto.EmpleadosActivos;
import co.recuca.novedades.aplicacion.puerto.MarcacionesDelEmpleado;
import co.recuca.novedades.aplicacion.puerto.NovedadRepositorio;

import java.time.YearMonth;
import java.util.List;
import java.util.Map;

/**
 * CU-053 · Consultar consolidado general mensual.
 *
 * <p>Trazabilidad: RF-TIE-03 · RN-11 (solo empleados activos), RN-17 (las
 * tres columnas de RF-TIE-03 y ninguna más: sin meta del mes ni saldo
 * final, porque esos conceptos no existen en el sistema).</p>
 *
 * <p>Sin auditoría: es una consulta. FE-01 (mes sin información) llega como
 * una fila por empleado con sus dos columnas en cero, no como una ausencia
 * de filas — un empleado activo sigue siendo una fila del consolidado
 * aunque no tenga ni marcaciones ni novedades ese mes.</p>
 */
public class ConsultarConsolidadoGeneralMensual {

    private final EmpleadosActivos empleados;
    private final NovedadRepositorio novedades;
    private final MarcacionesDelEmpleado marcaciones;
    private final Reloj reloj;

    public ConsultarConsolidadoGeneralMensual(EmpleadosActivos empleados, NovedadRepositorio novedades,
                                              MarcacionesDelEmpleado marcaciones, Reloj reloj) {
        this.empleados = empleados;
        this.novedades = novedades;
        this.marcaciones = marcaciones;
        this.reloj = reloj;
    }

    public record Fila(EmpleadosActivos.Resumen empleado, long diasConMarcacion, long diasCubiertosPorNovedades) {}

    /** FA-01 · {@code cargoId}/{@code area} nulos = sin filtrar. {@code mes} nulo = el mes actual. */
    public List<Fila> ejecutar(YearMonth mes, Long cargoId, String area) {
        YearMonth elMes = mes == null ? YearMonth.from(reloj.hoy()) : mes;
        Map<Long, Long> conMarcacion = marcaciones.diasConMarcacionPorEmpleado(elMes);
        Map<Long, Long> cubiertos = novedades.diasCubiertosPorEmpleado(elMes);

        return empleados.listar(cargoId, area).stream()
                .map(e -> new Fila(e, conMarcacion.getOrDefault(e.id().valor(), 0L),
                        cubiertos.getOrDefault(e.id().valor(), 0L)))
                .toList();
    }
}
