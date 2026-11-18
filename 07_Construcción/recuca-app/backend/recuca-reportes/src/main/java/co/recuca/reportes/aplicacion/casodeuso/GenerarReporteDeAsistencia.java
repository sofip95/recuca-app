package co.recuca.reportes.aplicacion.casodeuso;

import co.recuca.reportes.aplicacion.puerto.LecturaDeAsistencia;
import co.recuca.reportes.aplicacion.puerto.LecturaDeAsistencia.EmpleadoDelReporte;
import co.recuca.reportes.dominio.RangoDelReporte;
import co.recuca.reportes.dominio.TiposDeNovedad;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * CU-116 · Generar reporte de asistencia y novedades (RF-REP-03, DEC-204).
 *
 * <p>Trazabilidad: RN-07 · RN-09 (el empleado no accede: el controlador exige
 * administrador) · RN-11 (solo empleados activos) · RN-17 y RN-18.</p>
 *
 * <h2>Qué no contiene, a propósito</h2>
 *
 * <p>Ninguna columna de tardanza, días requeridos, cumplimiento, meta ni
 * saldo (criterio 2): la empresa no tiene jornada establecida y esas cifras
 * no existirían contra ninguna referencia. Las ausencias injustificadas que
 * aparecen en el desglose son las que el administrador registró como novedad
 * (criterio 3); el reporte no deduce ninguna de la falta de marcación.</p>
 *
 * <p>Es CU-053 (consolidado mensual) llevado a un rango cualquiera, con la
 * cédula, el desglose por tipo y los totales por cargo (FA-01). CU-053 sigue
 * en el panel general tal como estaba.</p>
 *
 * <p>FE-01 · un periodo sin información devuelve igual una fila por empleado
 * activo, con sus valores en cero.</p>
 */
public class GenerarReporteDeAsistencia {

    static final String SIN_CARGO = "Sin cargo";

    private final LecturaDeAsistencia lectura;

    public GenerarReporteDeAsistencia(LecturaDeAsistencia lectura) {
        this.lectura = lectura;
    }

    public record FilaDeAsistencia(EmpleadoDelReporte empleado, long diasConMarcacion,
                                   long diasCubiertosPorNovedades, Map<String, Long> diasPorTipo) {}

    /** FA-01 · los totales agregados por cargo. Los días se suman empleado a empleado. */
    public record TotalPorCargo(Long cargoId, String cargo, String area, long empleados, long diasConMarcacion,
                                long diasCubiertosPorNovedades, Map<String, Long> diasPorTipo) {}

    public record Reporte(RangoDelReporte rango, List<FilaDeAsistencia> filas, List<TotalPorCargo> totalesPorCargo) {}

    public Reporte ejecutar(LocalDate desde, LocalDate hasta, Long cargoId, String area) {
        RangoDelReporte rango = RangoDelReporte.de(desde, hasta);
        String elArea = area == null || area.isBlank() ? null : area.strip();

        Map<Long, Long> conMarcacion = lectura.diasConMarcacion(rango);
        Map<Long, Long> cubiertos = lectura.diasCubiertosPorNovedades(rango);
        Map<Long, Map<String, Long>> porTipo = lectura.diasCubiertosPorTipo(rango);

        List<FilaDeAsistencia> filas = lectura.empleadosActivos(cargoId, elArea).stream()
                .map(e -> new FilaDeAsistencia(e, conMarcacion.getOrDefault(e.id(), 0L),
                        cubiertos.getOrDefault(e.id(), 0L), ordenado(porTipo.getOrDefault(e.id(), Map.of()))))
                .toList();

        return new Reporte(rango, filas, totalesPorCargo(filas));
    }

    static List<TotalPorCargo> totalesPorCargo(List<FilaDeAsistencia> filas) {
        Map<Long, List<FilaDeAsistencia>> porCargo = new LinkedHashMap<>();
        for (FilaDeAsistencia f : filas) {
            porCargo.computeIfAbsent(f.empleado().cargoId(), c -> new java.util.ArrayList<>()).add(f);
        }
        return porCargo.values().stream()
                .map(grupo -> {
                    EmpleadoDelReporte primero = grupo.getFirst().empleado();
                    Map<String, Long> dias = new LinkedHashMap<>();
                    for (FilaDeAsistencia f : grupo) {
                        f.diasPorTipo().forEach((tipo, n) -> dias.merge(tipo, n, Long::sum));
                    }
                    return new TotalPorCargo(primero.cargoId(),
                            primero.cargo() == null ? SIN_CARGO : primero.cargo(), primero.area(), grupo.size(),
                            grupo.stream().mapToLong(FilaDeAsistencia::diasConMarcacion).sum(),
                            grupo.stream().mapToLong(FilaDeAsistencia::diasCubiertosPorNovedades).sum(),
                            ordenado(dias));
                })
                .sorted(Comparator.comparing(TotalPorCargo::cargo, String.CASE_INSENSITIVE_ORDER))
                .toList();
    }

    /** El desglose en el orden del catálogo, sin los tipos en cero. */
    private static Map<String, Long> ordenado(Map<String, Long> dias) {
        Map<String, Long> resultado = new LinkedHashMap<>();
        for (String tipo : TiposDeNovedad.TODOS) {
            Long n = dias.get(tipo);
            if (n != null && n > 0) {
                resultado.put(tipo, n);
            }
        }
        dias.forEach((tipo, n) -> {
            if (!resultado.containsKey(tipo) && Objects.requireNonNullElse(n, 0L) > 0) {
                resultado.put(tipo, n);
            }
        });
        return resultado;
    }
}
