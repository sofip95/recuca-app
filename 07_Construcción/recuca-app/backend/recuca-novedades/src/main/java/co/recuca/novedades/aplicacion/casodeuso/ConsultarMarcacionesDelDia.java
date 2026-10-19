package co.recuca.novedades.aplicacion.casodeuso;

import co.recuca.compartido.dominio.Reloj;
import co.recuca.novedades.aplicacion.puerto.EmpleadosActivos;
import co.recuca.novedades.aplicacion.puerto.MarcacionesDelEmpleado;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Marcaciones del día del panel general de ausentismo · quién registró su
 * llegada o salida (M07, Hikvision) ese día y a qué hora, con el nombre del
 * empleado resuelto. No es un caso de uso del documento de especificación:
 * nace de un pedido directo de Sofía, mismo origen que
 * {@link ConsultarCalendarioGeneralMensual}, para ver en el propio
 * calendario de ausentismo quién sí llegó a trabajar el día seleccionado.
 *
 * <p>Sin auditoría: es una consulta, mismo criterio que
 * {@link ConsultarConsolidadoGeneralMensual}.</p>
 */
public class ConsultarMarcacionesDelDia {

    private final MarcacionesDelEmpleado marcaciones;
    private final EmpleadosActivos empleados;
    private final Reloj reloj;

    public ConsultarMarcacionesDelDia(MarcacionesDelEmpleado marcaciones, EmpleadosActivos empleados, Reloj reloj) {
        this.marcaciones = marcaciones;
        this.empleados = empleados;
        this.reloj = reloj;
    }

    public record MarcacionDelDia(long empleadoId, String nombreEmpleado, String tipo, Instant ocurridaEn,
                                  String origen) {}

    /** {@code fecha} nula = hoy (mismo criterio que CU-048). */
    public List<MarcacionDelDia> ejecutar(LocalDate fecha) {
        LocalDate laFecha = fecha == null ? reloj.hoy() : fecha;
        Map<Long, String> nombresPorId = empleados.listar(null, null).stream()
                .collect(Collectors.toMap(e -> e.id().valor(), EmpleadosActivos.Resumen::nombreCompleto));

        return marcaciones.delDia(laFecha).stream()
                .map(m -> new MarcacionDelDia(
                        m.empleadoId(),
                        nombresPorId.getOrDefault(m.empleadoId(), "Empleado n.º " + m.empleadoId()),
                        m.tipo(),
                        m.ocurridaEn(),
                        m.origen()))
                .toList();
    }
}
