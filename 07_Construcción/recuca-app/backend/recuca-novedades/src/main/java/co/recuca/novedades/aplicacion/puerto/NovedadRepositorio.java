package co.recuca.novedades.aplicacion.puerto;

import co.recuca.compartido.dominio.EmpleadoId;
import co.recuca.novedades.dominio.NovedadDeAusentismo;
import co.recuca.novedades.dominio.NovedadId;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Puerto de persistencia de {@link NovedadDeAusentismo} ({@code novedades.novedad_ausentismo}). */
public interface NovedadRepositorio {

    NovedadDeAusentismo guardar(NovedadDeAusentismo novedad);

    Optional<NovedadDeAusentismo> porId(NovedadId id);

    /** CU-049 · todas las del empleado, de la más reciente a la más antigua. Incluye rechazadas y canceladas (RN-19). */
    List<NovedadDeAusentismo> historialDe(EmpleadoId empleadoId);

    /** CU-041 paso 1 · la bandeja del administrador: lo que espera decisión. */
    List<NovedadDeAusentismo> pendientesDeAprobacion();

    /**
     * CU-040 FE-03, CU-044 FE-02 · si ya existe otra novedad del mismo
     * empleado (en curso: pendiente o aprobada) cuyo periodo se solapa con
     * el indicado. Es una advertencia, no un bloqueo (FE-03 no bloquea).
     */
    boolean seSolapaConOtra(EmpleadoId empleadoId, LocalDate fechaInicio, LocalDate fechaFin);

    /**
     * CU-041 (DEC-214) · lo mismo, pero solo contra lo ya aprobado: al aprobar una
     * solicitud, ella misma sigue pendiente y no debe contarse.
     */
    boolean seSolapaConAprobada(EmpleadoId empleadoId, LocalDate fechaInicio, LocalDate fechaFin);

    /** CU-048 · empleados con una novedad aprobada vigente en la fecha dada. */
    List<NovedadDeAusentismo> vigentesEnFecha(LocalDate fecha);

    /**
     * Calendario general (DEC-167) · todas las novedades aprobadas cuyo
     * periodo toca el mes indicado, aunque empiecen o terminen fuera de él.
     * Mismo criterio de estado que {@link #vigentesEnFecha}: solo lo
     * confirmado, no lo pendiente de decidir.
     */
    List<NovedadDeAusentismo> enElMes(YearMonth mes);

    /**
     * CU-053 · días naturales del mes cubiertos por novedades aprobadas, por
     * empleado (clave: el identificador del empleado). Una novedad que
     * abarca varios meses aporta solo los días que caen dentro de este
     * (CU-050 FA-01): la intersección entre su rango y el del mes, no {@code
     * dias_totales} completo, que puede corresponder a otro mes también.
     */
    Map<Long, Long> diasCubiertosPorEmpleado(YearMonth mes);

    /**
     * RN-14 · cancela por retiro las que estén {@code PENDIENTE} y devuelve
     * las que fueron canceladas (ver {@code EstadoDeNovedad#esCancelablePorRetiro}).
     */
    List<NovedadDeAusentismo> cancelarPendientesPorRetiro(EmpleadoId empleadoId);

    /** CU-047 · el resumen de indicadores del panel de ausentismo, para un periodo y un filtro opcional. */
    ResumenDeIndicadores resumenDeIndicadores(LocalDate desde, LocalDate hasta, Long cargoId, String area,
                                              LocalDate hoy);

    /**
     * Exportar caracterización de ausentismo (RGH-008), a pedido directo de
     * Sofía: todas las novedades {@code APROBADA} de un año que tocan ese
     * año (una novedad que empieza en diciembre y termina en enero entra en
     * los dos), con los datos del empleado que el reporte necesita — mismo
     * criterio que {@link #resumenDeIndicadores}, que ya cruza con
     * {@code empleados.empleado}/{@code cargo} para sus filtros.
     */
    List<FilaDeCaracterizacion> caracterizacionDeAusentismo(int anio);

    /**
     * N° total de trabajadores por mes del año (N.T.T. de la caracterización):
     * empleados con un periodo laboral vigente en algún día de ese mes. Insumo
     * para las horas-hombre-trabajadas (H.H.T.), que el llamador deriva
     * multiplicando por 8 horas y los días hábiles del mes — esta clase no
     * conoce esa fórmula, solo cuenta cabezas.
     */
    Map<YearMonth, Long> empleadosActivosPorMes(int anio);

    /**
     * CU-047 (ampliado) · una fila de la caracterización de ausentismo: el
     * empleado, su tipo de novedad y los datos que el reporte necesita, sin
     * las columnas de costo (fuera de esta primera entrega).
     */
    record FilaDeCaracterizacion(String nombreEmpleado, String cedula, String cargo, String area,
                                 co.recuca.novedades.dominio.TipoDeNovedad tipo, LocalDate fechaInicio,
                                 LocalDate fechaFin, java.math.BigDecimal diasHabiles,
                                 java.math.BigDecimal diasTotales, boolean remunerada, String motivo,
                                 String codigoEnfermedad, String entidadExpedidora,
                                 java.math.BigDecimal salarioBase) {}

    /**
     * CU-047 paso 3 (RF-AUS-07).
     *
     * @param diasPerdidos    suma de días totales digitados en el periodo (RN-12, RN-17)
     * @param ausentesHoy     empleados con novedad aprobada vigente hoy
     * @param incapacidadesActivas novedades de causa médica aprobadas vigentes hoy
     * @param ausenciasInjustificadas cuántas AUSENCIA_INJUSTIFICADA hay en el periodo
     * @param causas          días totales por tipo de novedad en el periodo, de mayor a menor
     */
    record ResumenDeIndicadores(java.math.BigDecimal diasPerdidos, long ausentesHoy, long incapacidadesActivas,
                                long ausenciasInjustificadas, List<CausaDeAusentismo> causas) {}

    record CausaDeAusentismo(String tipo, java.math.BigDecimal diasTotales, long cantidad) {}
}
