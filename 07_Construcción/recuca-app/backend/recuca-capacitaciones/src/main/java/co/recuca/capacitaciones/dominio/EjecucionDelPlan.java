package co.recuca.capacitaciones.dominio;

import co.recuca.compartido.dominio.ReglaDeNegocioViolada;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.YearMonth;
import java.util.List;
import java.util.Optional;

/**
 * CU-083 · porcentaje de ejecución de un plan en un periodo (RF-CAP-03).
 *
 * <h2>Qué cuenta (DEC-205)</h2>
 *
 * <p>La unidad es la <b>sesión</b>: cada mes programado de cada actividad.
 * Contar por actividad dejaría una actividad mensual en 0 % hasta diciembre.
 * Una sesión está ejecutada cuando tiene evidencias cargadas o al menos una
 * asistencia confirmada por QR; la asistencia registrada a mano no basta
 * sola. Las canceladas por reprogramación no cuentan. Esto coincide con el
 * cronograma mensual del Formato de Actividades SST.</p>
 *
 * <p>FE-01: sin sesiones en el periodo no hay porcentaje, y no cero: cero
 * sugeriría incumplimiento donde no hay compromiso.</p>
 */
public record EjecucionDelPlan(int programadas, int ejecutadas, int pendientes, int vencidasSinEjecutar,
                               Optional<BigDecimal> porcentaje) {

    /** El periodo de FA-01: un mes, un trimestre o el año, siempre dentro del año del plan. */
    public record Periodo(int anio, int mesDesde, int mesHasta) {
        public Periodo {
            if (mesDesde < 1 || mesHasta > 12 || mesHasta < mesDesde) {
                throw new ReglaDeNegocioViolada("PERIODO_INVALIDO", "El periodo de consulta no es válido.");
            }
        }

        public static Periodo anio(int anio) {
            return new Periodo(anio, 1, 12);
        }

        public static Periodo mes(int anio, int mes) {
            return new Periodo(anio, mes, mes);
        }

        public static Periodo trimestre(int anio, int trimestre) {
            if (trimestre < 1 || trimestre > 4) {
                throw new ReglaDeNegocioViolada("PERIODO_INVALIDO", "El trimestre va de 1 a 4.");
            }
            return new Periodo(anio, (trimestre - 1) * 3 + 1, trimestre * 3);
        }

        public boolean contiene(SesionDeActividad s) {
            return s.anio() == anio && s.mes() >= mesDesde && s.mes() <= mesHasta;
        }
    }

    public static EjecucionDelPlan calcular(List<SesionDeActividad> sesiones, Periodo periodo, YearMonth actual) {
        int ejecutadas = 0;
        int pendientes = 0;
        int vencidas = 0;
        for (SesionDeActividad s : sesiones) {
            if (!periodo.contiene(s)) continue;
            switch (s.situacionEn(actual)) {
                case EJECUTADA -> ejecutadas++;
                case PENDIENTE -> pendientes++;
                case VENCIDA_SIN_EJECUTAR -> vencidas++;
                case CANCELADA -> { }
            }
        }
        int programadas = ejecutadas + pendientes + vencidas;
        Optional<BigDecimal> porcentaje = programadas == 0 ? Optional.empty()
                : Optional.of(BigDecimal.valueOf(ejecutadas * 100L)
                        .divide(BigDecimal.valueOf(programadas), 1, RoundingMode.HALF_UP));
        return new EjecucionDelPlan(programadas, ejecutadas, pendientes, vencidas, porcentaje);
    }
}
