package co.recuca.reportes.aplicacion.puerto;

import co.recuca.reportes.dominio.RangoDelReporte;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * CU-117 · lectura de {@code novedades.novedad_ausentismo} con los datos del
 * empleado que el reporte muestra (puerto diminuto, DEC-066, DEC-204). Solo
 * lee: un reporte que pudiera escribir sería una vía paralela de edición sin
 * las validaciones de M05 (nota de arquitectura de M13).
 */
public interface LecturaDeAusentismos {

    /**
     * Las novedades cuyo periodo toca el rango (aunque empiecen o terminen
     * fuera de él), ordenadas por fecha de inicio.
     */
    List<FilaDeAusentismo> novedadesDelPeriodo(Filtro filtro);

    /** CU-117 paso 5 · una novedad con los datos de detalle y sus soportes; vacío si no existe. */
    Optional<DetalleDeNovedad> detalle(long novedadId);

    /**
     * Los filtros de CU-117 paso 4 y FA-01. Un valor nulo (o un conjunto
     * vacío en {@code tipos}) significa «sin filtrar».
     *
     * @param tipos                     los tipos admitidos; FA-01 lo llena con los tres de causa médica
     * @param incluirPeriodosAnteriores RN-13 · sin él, solo las novedades del periodo laboral vigente de cada empleado
     */
    record Filtro(RangoDelReporte rango, Set<String> tipos, String estado, Long cargoId, String area,
                  Long empleadoId, boolean incluirPeriodosAnteriores) {}

    /** Una fila del reporte (CU-117 paso 2, campos de RF-AUS-09). */
    record FilaDeAusentismo(long novedadId, long empleadoId, String nombreEmpleado, String cedula, String cargo,
                            String area, String tipo, LocalDate fechaInicio, LocalDate fechaFin,
                            BigDecimal diasHabiles, BigDecimal diasTotales, String estado, boolean remunerada,
                            boolean tieneSoporte, boolean delPeriodoVigente) {}

    /**
     * CU-117 paso 5 · el detalle. {@code codigoEnfermedad} es dato de salud
     * (artículo 5 de la Ley 1581): viaja descifrado solo aquí, nunca en la
     * tabla del reporte.
     */
    record DetalleDeNovedad(FilaDeAusentismo fila, String motivo, String codigoEnfermedad,
                            String entidadExpedidora, String origen, String motivoResolucion, Instant creadaEn,
                            List<Soporte> soportes) {}

    /** Una versión del soporte documental (CU-043), la vigente primero. */
    record Soporte(int numero, String nombreOriginal, String formato, long tamanoBytes, Instant fechaCarga,
                   boolean vigente) {}
}
