package co.recuca.reportes.aplicacion.casodeuso;

import co.recuca.reportes.aplicacion.puerto.LecturaDeAusentismos;
import co.recuca.reportes.aplicacion.puerto.LecturaDeAusentismos.FilaDeAusentismo;
import co.recuca.reportes.aplicacion.puerto.LecturaDeAusentismos.Filtro;
import co.recuca.reportes.dominio.RangoDelReporte;
import co.recuca.reportes.dominio.TiposDeNovedad;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * CU-117 · Generar reporte de ausentismos por periodo (RF-REP-04, DEC-204).
 *
 * <p>Trazabilidad: RN-07 · RN-09 (solo el administrador: el controlador lo
 * exige) · RN-12 (los días son los digitados; el reporte los <b>suma</b>, no
 * los recalcula ni los recorta al rango: una novedad que cruza el borde del
 * periodo aporta sus días completos, porque el criterio 2 exige que el total
 * coincida con la suma de lo digitado) · RN-13 (por defecto, solo el periodo
 * laboral vigente) · RN-19.</p>
 *
 * <h2>Qué estados entran y cuáles suman (DEC-204)</h2>
 *
 * <p>La tabla muestra novedades en cualquier estado, porque el caso de uso
 * pide la columna «estado» y una solicitud pendiente o rechazada también es
 * parte del seguimiento. Los totales, en cambio, suman solo las {@code
 * APROBADA}: las pendientes todavía no tienen días (CU-039), y las rechazadas
 * o canceladas no ocurrieron. Mismo criterio que el panel de indicadores
 * (CU-047).</p>
 *
 * <p>Sin auditoría: es una consulta en pantalla. Lo que se audita es lo que
 * sale del sistema (la caracterización RGH-008, la descarga de un soporte).</p>
 */
public class GenerarReporteDeAusentismos {

    private final LecturaDeAusentismos lectura;

    public GenerarReporteDeAusentismos(LecturaDeAusentismos lectura) {
        this.lectura = lectura;
    }

    /**
     * @param soloCausaMedica FA-01 · aislar incapacidad común, accidente de trabajo y enfermedad laboral
     */
    public record Peticion(LocalDate desde, LocalDate hasta, String tipo, boolean soloCausaMedica, String estado,
                           Long cargoId, String area, Long empleadoId, boolean incluirPeriodosAnteriores) {}

    /** FA-02 · la distribución por causa: solo novedades aprobadas, de más a menos días. */
    public record TotalPorTipo(String tipo, boolean causaMedica, long cantidad, BigDecimal diasHabiles,
                               BigDecimal diasTotales, BigDecimal porcentajeDeDias) {}

    /** Paso 3 · los días acumulados (solo aprobadas) y cuántas filas quedaron fuera de la suma. */
    public record Totales(long novedades, long aprobadas, BigDecimal diasHabiles, BigDecimal diasTotales) {}

    /** {@code sinNovedades} es FE-01: la pantalla lo dice expresamente en vez de dibujar una tabla vacía. */
    public record Reporte(RangoDelReporte rango, List<FilaDeAusentismo> filas, List<TotalPorTipo> totalesPorTipo,
                          Totales totales, boolean sinNovedades) {}

    public Reporte ejecutar(Peticion p) {
        RangoDelReporte rango = RangoDelReporte.de(p.desde(), p.hasta());
        String tipo = TiposDeNovedad.exigirTipo(p.tipo());
        String estado = TiposDeNovedad.exigirEstado(p.estado());
        String area = p.area() == null || p.area().isBlank() ? null : p.area().strip();

        List<FilaDeAusentismo> filas;
        if (p.soloCausaMedica() && tipo != null && !TiposDeNovedad.CAUSA_MEDICA.contains(tipo)) {
            // Pedir «solo causa médica» y a la vez un tipo que no lo es no tiene ninguna fila posible.
            filas = List.of();
        } else {
            Set<String> tipos = tipo != null ? Set.of(tipo)
                    : p.soloCausaMedica() ? TiposDeNovedad.CAUSA_MEDICA : Set.of();
            filas = lectura.novedadesDelPeriodo(new Filtro(rango, tipos, estado, p.cargoId(), area,
                    p.empleadoId(), p.incluirPeriodosAnteriores()));
        }
        return armar(rango, filas);
    }

    static Reporte armar(RangoDelReporte rango, List<FilaDeAusentismo> filas) {
        List<FilaDeAusentismo> aprobadas = filas.stream().filter(f -> "APROBADA".equals(f.estado())).toList();
        BigDecimal habiles = sumar(aprobadas, true);
        BigDecimal totales = sumar(aprobadas, false);

        Map<String, List<FilaDeAusentismo>> porTipo = new LinkedHashMap<>();
        for (FilaDeAusentismo f : aprobadas) {
            porTipo.computeIfAbsent(f.tipo(), t -> new java.util.ArrayList<>()).add(f);
        }
        List<TotalPorTipo> totalesPorTipo = porTipo.entrySet().stream()
                .map(e -> {
                    BigDecimal diasTotales = sumar(e.getValue(), false);
                    return new TotalPorTipo(e.getKey(), TiposDeNovedad.CAUSA_MEDICA.contains(e.getKey()),
                            e.getValue().size(), sumar(e.getValue(), true), diasTotales,
                            porcentaje(diasTotales, totales));
                })
                .sorted(Comparator.comparing(TotalPorTipo::diasTotales).reversed()
                        .thenComparing(t -> TiposDeNovedad.TODOS.indexOf(t.tipo())))
                .toList();

        return new Reporte(rango, filas, totalesPorTipo,
                new Totales(filas.size(), aprobadas.size(), habiles, totales), filas.isEmpty());
    }

    private static BigDecimal sumar(List<FilaDeAusentismo> filas, boolean habiles) {
        return filas.stream()
                .map(f -> habiles ? f.diasHabiles() : f.diasTotales())
                .filter(java.util.Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private static BigDecimal porcentaje(BigDecimal parte, BigDecimal total) {
        if (total.signum() == 0) {
            return BigDecimal.ZERO.setScale(1);
        }
        return parte.multiply(BigDecimal.valueOf(100)).divide(total, 1, RoundingMode.HALF_UP);
    }
}
