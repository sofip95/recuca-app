package co.recuca.novedades.aplicacion.casodeuso;

import co.recuca.compartido.dominio.Reloj;
import co.recuca.novedades.aplicacion.puerto.NovedadRepositorio;
import co.recuca.novedades.dominio.NovedadDeAusentismo;

import java.time.LocalDate;
import java.util.List;

/**
 * CU-048 · Consultar listado de personal ausente del día.
 *
 * <p>Trazabilidad: RF-AUS-08 · RN-04, RN-11 (solo empleados activos — lo
 * garantiza {@code NovedadRepositorio.vigentesEnFecha}, que solo puede
 * apuntar a novedades de periodos laborales, y RN-13 exige que sean del
 * vigente), RN-17 (la ausencia la determina la novedad registrada, no la
 * falta de marcación: sin días de asistencia obligatoria, no marcar no
 * significa estar ausente — esta consulta ni siquiera toca {@code
 * asistencia.marcacion}).</p>
 *
 * <p>Sin auditoría: es una consulta.</p>
 */
public class ConsultarAusentesDelDia {

    private final NovedadRepositorio novedades;
    private final Reloj reloj;

    public ConsultarAusentesDelDia(NovedadRepositorio novedades, Reloj reloj) {
        this.novedades = novedades;
        this.reloj = reloj;
    }

    /** FA-01 · {@code fecha} nula = hoy. */
    public List<NovedadDeAusentismo> ejecutar(LocalDate fecha) {
        return novedades.vigentesEnFecha(fecha == null ? reloj.hoy() : fecha);
    }
}
