package co.recuca.arranque.persistencia;

import co.recuca.compartido.dominio.EmpleadoId;
import co.recuca.compartido.dominio.PeriodoLaboralId;
import co.recuca.empleados.aplicacion.puerto.PeriodoLaboralRepositorio;
import co.recuca.empleados.dominio.EstadoDelPeriodo;
import co.recuca.empleados.dominio.MotivoDeRetiro;
import co.recuca.empleados.dominio.PeriodoLaboral;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Repository
@Transactional
public class PeriodoLaboralAdaptador implements PeriodoLaboralRepositorio {

    private final PeriodoLaboralJpa jpa;

    public PeriodoLaboralAdaptador(PeriodoLaboralJpa jpa) {
        this.jpa = jpa;
    }

    @Override
    public PeriodoLaboral guardar(PeriodoLaboral periodo, EmpleadoId empleadoId) {
        PeriodoLaboralEntidad e = periodo.id()
                .flatMap(id -> jpa.findById(id.valor()))
                .orElseGet(PeriodoLaboralEntidad::new);

        e.setEmpleadoId(empleadoId.valor());
        e.setNumeroVinculo((short) periodo.numeroVinculo());
        e.setFechaInicio(periodo.fechaInicio());
        e.setEstado(periodo.estado().name());
        e.setFechaRetiro(periodo.fechaRetiro().orElse(null));
        e.setMotivoRetiro(periodo.motivoRetiro().map(Enum::name).orElse(null));
        e.setObservacionesRetiro(periodo.observacionesRetiro().orElse(null));

        // saveAndFlush y no save: sin el vaciado, una violación de
        // uq_periodo_uno_vigente —abrir un vínculo con otro ya abierto— no saldría
        // aquí sino al cerrar la transacción, fuera del manejador que sabe
        // traducirla a un mensaje (INV-PER-01).
        return aDominio(jpa.saveAndFlush(e));
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<PeriodoLaboral> vigenteDe(EmpleadoId empleadoId) {
        return jpa.vigenteDe(empleadoId.valor()).map(PeriodoLaboralAdaptador::aDominio);
    }

    @Override
    @Transactional(readOnly = true)
    public List<PeriodoLaboral> de(EmpleadoId empleadoId) {
        return jpa.deEmpleado(empleadoId.valor()).stream()
                .map(PeriodoLaboralAdaptador::aDominio).toList();
    }

    private static PeriodoLaboral aDominio(PeriodoLaboralEntidad e) {
        return PeriodoLaboral.rehidratar(
                PeriodoLaboralId.de(e.getId()),
                EmpleadoId.de(e.getEmpleadoId()),
                e.getNumeroVinculo(),
                e.getFechaInicio(),
                EstadoDelPeriodo.valueOf(e.getEstado()),
                e.getFechaRetiro(),
                e.getMotivoRetiro() == null ? null : MotivoDeRetiro.valueOf(e.getMotivoRetiro()),
                e.getObservacionesRetiro());
    }
}
