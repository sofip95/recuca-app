package co.recuca.arranque.persistencia;

import co.recuca.compartido.dominio.ArchivoAlmacenado;
import co.recuca.compartido.dominio.CuentaAccesoId;
import co.recuca.compartido.dominio.EmpleadoId;
import co.recuca.compartido.dominio.EstadoDeFirma;
import co.recuca.compartido.dominio.PeriodoLaboralId;
import co.recuca.documental.aplicacion.puerto.DocumentoEmpleadoRepositorio;
import co.recuca.documental.dominio.DocumentoEmpleado;
import co.recuca.documental.dominio.DocumentoId;
import co.recuca.documental.dominio.EstadoDelDocumento;
import co.recuca.documental.dominio.OrigenDeLaVersion;
import co.recuca.documental.dominio.TipoDocumentoId;
import co.recuca.documental.dominio.VersionDocumento;
import co.recuca.documental.dominio.VersionDocumentoId;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

/**
 * Persistencia de los documentos del empleado y sus versiones (CU-021, CU-023,
 * CU-026, CU-028, CU-029).
 */
@Repository
@Transactional
public class DocumentoEmpleadoAdaptador implements DocumentoEmpleadoRepositorio {

    private final DocumentoEmpleadoJpa documentos;
    private final VersionDocumentoJpa versiones;

    public DocumentoEmpleadoAdaptador(DocumentoEmpleadoJpa documentos, VersionDocumentoJpa versiones) {
        this.documentos = documentos;
        this.versiones = versiones;
    }

    @Override
    public DocumentoEmpleado guardar(DocumentoEmpleado documento) {
        DocumentoEmpleadoEntidad e = documento.id()
                .flatMap(id -> documentos.findById(id.valor()))
                .orElseGet(DocumentoEmpleadoEntidad::new);

        e.setEmpleadoId(documento.empleadoId().valor());
        e.setPeriodoLaboralId(documento.periodoLaboralId().valor());
        e.setTipoDocumentoId(documento.tipoDocumentoId().map(TipoDocumentoId::valor).orElse(null));
        e.setNombre(documento.nombre());
        e.setTieneVencimiento(documento.tieneVencimiento());
        e.setFechaVencimiento(documento.fechaVencimiento().orElse(null));
        e.setEstado(documento.estado().name());
        e.setMotivoRetiro(documento.motivoRetiro().orElse(null));
        e.setEstadoFirma(documento.estadoFirma().map(EstadoDeFirma::name).orElse(null));
        e.setMotivoRechazoFirma(documento.motivoRechazoFirma().orElse(null));

        // saveAndFlush: la violación de uq_documento_tipo_vigente (si dos
        // cargas concurrentes intentaran crear el mismo tipo a la vez) debe
        // salir aquí, dentro del manejador que sabe traducirla.
        return aDominio(documentos.saveAndFlush(e));
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<DocumentoEmpleado> porId(DocumentoId id) {
        return documentos.findById(id.valor()).map(this::aDominio);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<DocumentoEmpleado> vigenteDe(PeriodoLaboralId periodoLaboralId, TipoDocumentoId tipoDocumentoId) {
        return documentos.vigenteDe(periodoLaboralId.valor(), tipoDocumentoId.valor()).map(this::aDominio);
    }

    @Override
    @Transactional(readOnly = true)
    public List<DocumentoEmpleado> porPeriodo(PeriodoLaboralId periodoLaboralId) {
        return documentos.findByPeriodoLaboralIdOrderByNombre(periodoLaboralId.valor()).stream()
                .map(this::aDominio).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<DocumentoEmpleado> vigentesConVencimiento() {
        return documentos.findByEstadoAndTieneVencimientoTrue(EstadoDelDocumento.VIGENTE.name()).stream()
                .map(this::aDominio).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<VersionDocumento> versionVigenteDe(DocumentoId documentoId) {
        return versiones.findByDocumentoEmpleadoIdAndVigenteTrue(documentoId.valor()).map(this::aDominioVersion);
    }

    @Override
    @Transactional(readOnly = true)
    public List<VersionDocumento> versionesDe(DocumentoId documentoId) {
        return versiones.findByDocumentoEmpleadoIdOrderByNumeroDesc(documentoId.valor()).stream()
                .map(this::aDominioVersion).toList();
    }

    @Override
    public VersionDocumento agregarVersion(VersionDocumento version) {
        // INV-DOC-02: si ya había una versión vigente, se marca no vigente
        // ANTES de insertar la nueva, para que nunca coexistan dos filas con
        // vigente = true, ni siquiera dentro de esta misma transacción.
        versiones.findByDocumentoEmpleadoIdAndVigenteTrue(version.documentoEmpleadoId().valor())
                .ifPresent(anterior -> versiones.marcarNoVigente(anterior.getId()));

        VersionDocumentoEntidad e = new VersionDocumentoEntidad();
        e.setDocumentoEmpleadoId(version.documentoEmpleadoId().valor());
        e.setNumero((short) version.numero());
        e.setArchivoRuta(version.archivo().ruta());
        e.setArchivoNombreOriginal(version.archivo().nombreOriginal());
        e.setArchivoFormato(version.archivo().formato());
        e.setArchivoTamanoBytes(version.archivo().tamanoBytes());
        e.setArchivoHash(version.archivo().hash());
        e.setFechaCarga(version.fechaCarga());
        e.setCargadoPor(version.cargadoPor().map(CuentaAccesoId::valor).orElse(null));
        e.setOrigen(version.origen().name());
        e.setSolicitudHabilitacionId(version.solicitudHabilitacionId().orElse(null));
        e.setVigente(true);

        return aDominioVersion(versiones.saveAndFlush(e));
    }

    private DocumentoEmpleado aDominio(DocumentoEmpleadoEntidad e) {
        return DocumentoEmpleado.rehidratar(
                DocumentoId.de(e.getId()),
                EmpleadoId.de(e.getEmpleadoId()),
                PeriodoLaboralId.de(e.getPeriodoLaboralId()),
                e.getTipoDocumentoId() == null ? null : TipoDocumentoId.de(e.getTipoDocumentoId()),
                e.getNombre(),
                e.isTieneVencimiento(),
                e.getFechaVencimiento(),
                EstadoDelDocumento.valueOf(e.getEstado()),
                e.getMotivoRetiro(),
                e.getEstadoFirma() == null ? null : EstadoDeFirma.valueOf(e.getEstadoFirma()),
                e.getMotivoRechazoFirma());
    }

    private VersionDocumento aDominioVersion(VersionDocumentoEntidad e) {
        return VersionDocumento.rehidratar(
                VersionDocumentoId.de(e.getId()),
                DocumentoId.de(e.getDocumentoEmpleadoId()),
                e.getNumero(),
                new ArchivoAlmacenado(e.getArchivoRuta(), e.getArchivoNombreOriginal(), e.getArchivoFormato(),
                        e.getArchivoTamanoBytes(), e.getArchivoHash()),
                e.getFechaCarga(),
                e.getCargadoPor() == null ? null : CuentaAccesoId.de(e.getCargadoPor()),
                OrigenDeLaVersion.valueOf(e.getOrigen()),
                e.getSolicitudHabilitacionId(),
                e.isVigente());
    }
}
