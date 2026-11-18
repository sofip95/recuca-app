package co.recuca.reportes.aplicacion.puerto;

import co.recuca.reportes.dominio.RangoDelReporte;

import java.util.List;
import java.util.Map;

/**
 * CU-116 · lectura de los empleados activos, de {@code asistencia.marcacion}
 * (M07) y de las novedades aprobadas (M05), por medio de la vista {@code
 * reportes.v_calendario_empleado} (V10). Puerto diminuto (DEC-066, DEC-204).
 *
 * <p>Las cifras son días calendario distintos dentro del rango: un día con
 * dos marcaciones cuenta una vez, y un día cubierto por dos novedades
 * aprobadas que se traslapan también (mismo criterio que CU-053). Nada se
 * compara contra una jornada: RN-17 y RN-18.</p>
 */
public interface LecturaDeAsistencia {

    /** RN-11 · los empleados activos, con su cargo, filtrados por cargo o área ({@code null} = sin filtrar). */
    List<EmpleadoDelReporte> empleadosActivos(Long cargoId, String area);

    /** Días distintos con al menos una marcación, por empleado (clave: id del empleado). */
    Map<Long, Long> diasConMarcacion(RangoDelReporte rango);

    /** Días distintos cubiertos por alguna novedad aprobada, por empleado. */
    Map<Long, Long> diasCubiertosPorNovedades(RangoDelReporte rango);

    /** Días distintos cubiertos por novedades aprobadas, por empleado y tipo (clave externa: id del empleado). */
    Map<Long, Map<String, Long>> diasCubiertosPorTipo(RangoDelReporte rango);

    record EmpleadoDelReporte(long id, String nombreCompleto, String cedula, Long cargoId, String cargo,
                              String area) {}
}
