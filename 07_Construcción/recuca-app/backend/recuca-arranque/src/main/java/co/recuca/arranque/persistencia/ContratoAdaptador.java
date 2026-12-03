package co.recuca.arranque.persistencia;

import co.recuca.compartido.dominio.ArchivoAlmacenado;
import co.recuca.compartido.dominio.EmpleadoId;
import co.recuca.compartido.dominio.EstadoDeFirma;
import co.recuca.compartido.dominio.PeriodoLaboralId;
import co.recuca.contratos.aplicacion.puerto.ContratoRepositorio;
import co.recuca.contratos.dominio.CargoId;
import co.recuca.contratos.dominio.Contrato;
import co.recuca.contratos.dominio.ContratoId;
import co.recuca.contratos.dominio.EstadoDelContrato;
import co.recuca.contratos.dominio.MotivoTerminacion;
import co.recuca.contratos.dominio.TipoContrato;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

/** Persistencia de los contratos (CU-031 a CU-033, CU-037, CU-038). */
@Repository
@Transactional
public class ContratoAdaptador implements ContratoRepositorio {

    private final ContratoJpa contratos;

    public ContratoAdaptador(ContratoJpa contratos) {
        this.contratos = contratos;
    }

    @Override
    public Contrato guardar(Contrato contrato) {
        ContratoEntidad e = contrato.id()
                .flatMap(id -> contratos.findById(id.valor()))
                .orElseGet(ContratoEntidad::new);

        e.setEmpleadoId(contrato.empleadoId().valor());
        e.setPeriodoLaboralId(contrato.periodoLaboralId().valor());
        e.setTipo(contrato.tipo().name());
        e.setCargoId(contrato.cargoId().valor());
        e.setAreaDependencia(contrato.areaDependencia());
        e.setFechaInicio(contrato.fechaInicio());
        e.setTieneVencimiento(contrato.tieneVencimiento());
        e.setFechaTerminacion(contrato.fechaTerminacion().orElse(null));
        e.setTienePeriodoDePrueba(contrato.tienePeriodoDePrueba());
        e.setDuracionPeriodoDePrueba(contrato.duracionPeriodoDePrueba().orElse(null));
        e.setUnidadPeriodoDePrueba(contrato.unidadPeriodoDePrueba().orElse(null));
        e.setEstado(contrato.estado().name());
        e.setMotivoTerminacion(contrato.motivoTerminacion().map(MotivoTerminacion::name).orElse(null));
        e.setFechaTerminacionEfectiva(contrato.fechaTerminacionEfectiva().orElse(null));
        e.setContratoAnteriorId(contrato.contratoAnteriorId().map(ContratoId::valor).orElse(null));
        contrato.archivo().ifPresent(a -> {
            e.setArchivoRuta(a.ruta());
            e.setArchivoNombreOriginal(a.nombreOriginal());
            e.setArchivoFormato(a.formato());
            e.setArchivoTamanoBytes(a.tamanoBytes());
            e.setArchivoHash(a.hash());
        });
        e.setPendienteDeFirma(contrato.pendienteDeFirma());
        e.setEstadoFirma(contrato.estadoFirma().map(EstadoDeFirma::name).orElse(null));
        e.setMotivoRechazoFirma(contrato.motivoRechazoFirma().orElse(null));

        // saveAndFlush: ex_contrato_sin_traslape (CU-031 FE-01, CU-032 FE-02)
        // debe salir aquí, dentro del manejador que sabe traducirla.
        return aDominio(contratos.saveAndFlush(e));
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Contrato> porId(ContratoId id) {
        return contratos.findById(id.valor()).map(this::aDominio);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Contrato> vigenteDe(PeriodoLaboralId periodoLaboralId) {
        return contratos.findByPeriodoLaboralIdAndEstado(periodoLaboralId.valor(), EstadoDelContrato.VIGENTE.name())
                .map(this::aDominio);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Contrato> porEmpleado(EmpleadoId empleadoId) {
        return contratos.findByEmpleadoIdOrderByFechaInicio(empleadoId.valor()).stream()
                .map(this::aDominio).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<Contrato> vigentesConVencimiento() {
        return contratos.vigentesConVencimiento().stream().map(this::aDominio).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<Contrato> vigentesConPeriodoDePrueba() {
        return contratos.vigentesConPeriodoDePrueba().stream().map(this::aDominio).toList();
    }

    private Contrato aDominio(ContratoEntidad e) {
        return Contrato.rehidratar(
                ContratoId.de(e.getId()),
                EmpleadoId.de(e.getEmpleadoId()),
                PeriodoLaboralId.de(e.getPeriodoLaboralId()),
                TipoContrato.valueOf(e.getTipo()),
                CargoId.de(e.getCargoId()),
                e.getAreaDependencia(),
                e.getFechaInicio(),
                e.isTieneVencimiento(),
                e.getFechaTerminacion(),
                e.getDuracionPeriodoDePrueba(),
                e.getUnidadPeriodoDePrueba(),
                EstadoDelContrato.valueOf(e.getEstado()),
                e.getMotivoTerminacion() == null ? null : MotivoTerminacion.valueOf(e.getMotivoTerminacion()),
                e.getFechaTerminacionEfectiva(),
                e.getContratoAnteriorId() == null ? null : ContratoId.de(e.getContratoAnteriorId()),
                archivoDe(e),
                e.getEstadoFirma() == null ? null : EstadoDeFirma.valueOf(e.getEstadoFirma()),
                e.getMotivoRechazoFirma());
    }

    private ArchivoAlmacenado archivoDe(ContratoEntidad e) {
        if (e.getArchivoRuta() == null) return null;
        return new ArchivoAlmacenado(e.getArchivoRuta(), e.getArchivoNombreOriginal(), e.getArchivoFormato(),
                e.getArchivoTamanoBytes(), e.getArchivoHash());
    }
}
