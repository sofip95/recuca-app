package co.recuca.novedades.aplicacion.casodeuso;

import co.recuca.compartido.dominio.ReglaDeNegocioViolada;
import co.recuca.compartido.dominio.EmpleadoId;
import co.recuca.novedades.aplicacion.puerto.NovedadRepositorio;
import co.recuca.novedades.aplicacion.puerto.PeriodoLaboralVigenteDelEmpleado;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;

/**
 * Lo que se revisa de las fechas de una ausencia nueva (DEC-214), igual para la
 * que radica el empleado (CU-039) y la que registra el administrador (CU-040 y
 * CU-044).
 *
 * <p>Dos niveles. Lo que solo puede ser un error al escribir se <b>rechaza</b>:
 * un año como 0027, o un rango de más de un año. Lo que puede ser legítimo se
 * <b>advierte</b> y se admite al confirmar (CU-040 FE-03): otra ausencia en esas
 * fechas, o una anterior al ingreso registrado.</p>
 */
final class RevisionDeFechas {

    static final LocalDate PRIMERA_FECHA_ADMITIDA = LocalDate.of(2000, 1, 1);
    static final int ANIOS_HACIA_ADELANTE = 2;
    static final int MAXIMO_DE_DIAS = 366;

    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final NovedadRepositorio novedades;
    private final PeriodoLaboralVigenteDelEmpleado periodoVigente;

    RevisionDeFechas(NovedadRepositorio novedades, PeriodoLaboralVigenteDelEmpleado periodoVigente) {
        this.novedades = novedades;
        this.periodoVigente = periodoVigente;
    }

    /** Se llama después de construir la novedad, que ya comprobó que el fin no sea anterior al inicio. */
    void exigir(EmpleadoId empleadoId, LocalDate inicio, LocalDate fin, LocalDate hoy, boolean confirmado) {
        if (inicio.isBefore(PRIMERA_FECHA_ADMITIDA) || fin.isAfter(hoy.plusYears(ANIOS_HACIA_ADELANTE))) {
            throw new ReglaDeNegocioViolada("FECHA_IMPROBABLE",
                    "Revise el año de las fechas: van del " + FECHA.format(inicio) + " al " + FECHA.format(fin) + ".");
        }
        long dias = ChronoUnit.DAYS.between(inicio, fin) + 1;
        if (dias > MAXIMO_DE_DIAS) {
            throw new ReglaDeNegocioViolada("RANGO_DEMASIADO_LARGO",
                    "Una ausencia no puede durar más de un año y estas fechas suman " + dias + " días. Revíselas.");
        }
        if (confirmado) {
            return;
        }

        boolean solapada = novedades.seSolapaConOtra(empleadoId, inicio, fin);
        LocalDate ingreso = periodoVigente.inicioDe(empleadoId).filter(inicio::isBefore).orElse(null);
        if (!solapada && ingreso == null) {
            return;
        }
        String aviso = (solapada ? "Ya hay una ausencia registrada o solicitada en esas fechas. " : "")
                + (ingreso != null ? "Las fechas son anteriores al ingreso registrado (" + FECHA.format(ingreso) + "). "
                                   : "")
                + "Confirme si desea continuar de todos modos.";
        throw new ReglaDeNegocioViolada(solapada ? "NOVEDAD_TRASLAPADA" : "NOVEDAD_ANTERIOR_AL_INGRESO", aviso);
    }
}
