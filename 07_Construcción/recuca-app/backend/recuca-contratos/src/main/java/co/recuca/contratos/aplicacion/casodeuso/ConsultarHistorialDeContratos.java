package co.recuca.contratos.aplicacion.casodeuso;

import co.recuca.compartido.dominio.PeriodoLaboralId;
import co.recuca.compartido.dominio.EmpleadoId;
import co.recuca.compartido.dominio.RecursoNoEncontrado;
import co.recuca.contratos.aplicacion.puerto.ContratoRepositorio;
import co.recuca.contratos.dominio.Contrato;
import co.recuca.contratos.dominio.ContratoId;

import java.util.List;

/**
 * CU-033 · Consultar historial de contratos.
 *
 * <p>Trazabilidad: RF-CON-02, RN-03 (el historial está completo por
 * construcción), RN-13, RN-19. Sin {@link co.recuca.compartido.auditoria
 * .Auditor}: es una lectura, y el Anexo H no tiene literal para ella
 * (DEC-091, mismo criterio que las cuatro consultas de M02).</p>
 */
public class ConsultarHistorialDeContratos {

    private final ContratoRepositorio contratos;

    public ConsultarHistorialDeContratos(ContratoRepositorio contratos) {
        this.contratos = contratos;
    }

    /** Todos los contratos del empleado, de cualquier periodo laboral, en orden cronológico. */
    public List<Contrato> historialDe(EmpleadoId empleadoId) {
        return contratos.porEmpleado(empleadoId);
    }

    /** CU-018 paso 5 y FA-01 · solo los contratos de un vínculo del empleado (DEC-207). */
    public List<Contrato> historialDelPeriodo(EmpleadoId empleadoId, PeriodoLaboralId periodo) {
        return contratos.porEmpleado(empleadoId).stream()
                .filter(c -> c.periodoLaboralId().equals(periodo))
                .toList();
    }

    /** Un contrato puntual, para descargar su documento real. */
    public Contrato porId(ContratoId id) {
        return contratos.porId(id).orElseThrow(() -> new RecursoNoEncontrado("El contrato no existe."));
    }
}
