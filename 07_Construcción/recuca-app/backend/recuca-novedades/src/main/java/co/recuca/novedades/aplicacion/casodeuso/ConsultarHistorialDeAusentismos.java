package co.recuca.novedades.aplicacion.casodeuso;

import co.recuca.compartido.dominio.PeriodoLaboralId;
import co.recuca.compartido.dominio.EmpleadoId;
import co.recuca.novedades.aplicacion.puerto.NovedadRepositorio;
import co.recuca.novedades.dominio.NovedadDeAusentismo;

import java.util.List;

/**
 * CU-049 · Consultar historial de ausentismos por empleado.
 *
 * <p>Trazabilidad: RF-AUS-09 · RN-09 (el empleado no accede a este
 * historial — no hay ruta que lo exponga), RN-13 (el {@code
 * periodoLaboralId} de cada novedad distingue el vínculo vigente de los
 * archivados; filtrar por uno u otro es responsabilidad del cliente),
 * RN-19 (las rechazadas y canceladas siguen apareciendo, {@code
 * historialDe} no filtra por estado).</p>
 *
 * <p>Sin auditoría: es una consulta.</p>
 */
public class ConsultarHistorialDeAusentismos {

    private final NovedadRepositorio novedades;

    public ConsultarHistorialDeAusentismos(NovedadRepositorio novedades) {
        this.novedades = novedades;
    }

    public List<NovedadDeAusentismo> ejecutar(EmpleadoId empleadoId) {
        return novedades.historialDe(empleadoId);
    }

    /** CU-018 paso 5 y FA-01 · solo las novedades de un vínculo del empleado (DEC-207). */
    public List<NovedadDeAusentismo> delPeriodo(EmpleadoId empleadoId, PeriodoLaboralId periodo) {
        return novedades.historialDe(empleadoId).stream()
                .filter(n -> n.periodoLaboralId().equals(periodo))
                .toList();
    }
}
