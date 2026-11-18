package co.recuca.reportes.dominio;

import co.recuca.compartido.dominio.ReglaDeNegocioViolada;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

/**
 * El periodo que el administrador elige para un reporte de M13 (CU-116 paso
 * 1, CU-117 paso 1): dos fechas incluidas en los dos extremos.
 *
 * <p>Un reporte no puede abarcar más de {@value #MAXIMO_DE_DIAS} días
 * (DEC-204). No es un límite del caso de uso sino una cota para que una
 * consulta mal escrita —un año tecleado con un dígito de más— no recorra la
 * historia completa: el reporte anual del SG-SST (Resolución 0312 de 2019,
 * artículo 30), que es el uso más largo que tiene, cabe entero.</p>
 */
public record RangoDelReporte(LocalDate desde, LocalDate hasta) {

    public static final int MAXIMO_DE_DIAS = 366;

    public RangoDelReporte {
        if (desde == null || hasta == null) {
            throw new ReglaDeNegocioViolada("RANGO_INCOMPLETO",
                    "El reporte necesita una fecha inicial y una final.");
        }
        if (hasta.isBefore(desde)) {
            throw new ReglaDeNegocioViolada("RANGO_INCOHERENTE",
                    "La fecha final no puede ser anterior a la inicial.");
        }
        if (ChronoUnit.DAYS.between(desde, hasta) + 1 > MAXIMO_DE_DIAS) {
            throw new ReglaDeNegocioViolada("RANGO_DEMASIADO_AMPLIO",
                    "Un reporte abarca como máximo " + MAXIMO_DE_DIAS + " días; acote el periodo.");
        }
    }

    public static RangoDelReporte de(LocalDate desde, LocalDate hasta) {
        return new RangoDelReporte(desde, hasta);
    }

    /** Cuántos días calendario abarca, contando los dos extremos. */
    public long dias() {
        return ChronoUnit.DAYS.between(desde, hasta) + 1;
    }
}
