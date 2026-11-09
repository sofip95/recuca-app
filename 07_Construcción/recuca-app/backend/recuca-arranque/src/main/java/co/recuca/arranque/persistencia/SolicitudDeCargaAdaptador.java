package co.recuca.arranque.persistencia;

import co.recuca.compartido.dominio.EmpleadoId;
import co.recuca.compartido.dominio.PeriodoLaboralId;
import co.recuca.documental.aplicacion.puerto.SolicitudDeCargaRepositorio;
import co.recuca.documental.dominio.EstadoDeSolicitud;
import co.recuca.documental.dominio.OrigenDeSolicitud;
import co.recuca.documental.dominio.SolicitudDeCargaDeDocumento;
import co.recuca.documental.dominio.SolicitudDeCargaId;
import co.recuca.documental.dominio.TipoDocumentoId;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

/**
 * Persistencia de las solicitudes de carga de documento (CU-022 a CU-025).
 */
@Repository
@Transactional
public class SolicitudDeCargaAdaptador implements SolicitudDeCargaRepositorio {

    private final SolicitudCargaDocumentoJpa jpa;
    private final JdbcTemplate jdbc;

    public SolicitudDeCargaAdaptador(SolicitudCargaDocumentoJpa jpa, JdbcTemplate jdbc) {
        this.jpa = jpa;
        this.jdbc = jdbc;
    }

    @Override
    public SolicitudDeCargaDeDocumento guardar(SolicitudDeCargaDeDocumento solicitud) {
        SolicitudCargaDocumentoEntidad e = solicitud.id()
                .flatMap(id -> jpa.findById(id.valor()))
                .orElseGet(SolicitudCargaDocumentoEntidad::new);

        e.setEmpleadoId(solicitud.empleadoId().valor());
        e.setPeriodoLaboralId(solicitud.periodoLaboralId().valor());
        e.setTipoDocumentoId(solicitud.tipoDocumentoId().map(TipoDocumentoId::valor).orElse(null));
        e.setNombreDocumento(solicitud.nombreDocumento().orElse(null));
        e.setOrigen(solicitud.origen().name());
        e.setEstado(solicitud.estado().name());
        e.setObservacion(solicitud.observacion().orElse(null));
        e.setMotivoEmpleado(solicitud.motivoEmpleado().orElse(null));
        e.setMotivoResolucion(solicitud.motivoResolucion().orElse(null));
        e.setCreadaEn(solicitud.creadaEn());
        e.setResueltaEn(solicitud.resueltaEn().orElse(null));
        e.setAtendidaEn(solicitud.atendidaEn().orElse(null));

        // saveAndFlush, no save: sin el vaciado, una violación de
        // ck_solicitud_origen_estado no saldría aquí sino al cerrar la
        // transacción, fuera del manejador que sabe traducirla.
        return aDominio(jpa.saveAndFlush(e));
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<SolicitudDeCargaDeDocumento> porId(SolicitudDeCargaId id) {
        return jpa.deCarga(id.valor()).map(this::aDominio);
    }

    @Override
    @Transactional(readOnly = true)
    public List<SolicitudDeCargaDeDocumento> enCursoDe(EmpleadoId empleadoId) {
        return jpa.enCursoDe(empleadoId.valor()).stream().map(this::aDominio).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<SolicitudDeCargaDeDocumento> historialDe(EmpleadoId empleadoId) {
        return jpa.historialDe(empleadoId.valor()).stream().map(this::aDominio).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<SolicitudDeCargaDeDocumento> pendientesDeAprobacion() {
        return jpa.pendientesDeAprobacion().stream().map(this::aDominio).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<SolicitudDeCargaDeDocumento> vigentes() {
        return jpa.vigentes().stream().map(this::aDominio).toList();
    }

    @Override
    public List<SolicitudDeCargaDeDocumento> cancelarPorRetiro(EmpleadoId empleadoId) {
        // resuelta_en se diligencia porque queda resuelta de forma automática y
        // terminal, no abandonada (mismo criterio que SolicitudesDeActualizacionJdbc,
        // M02). Filtra por tipo: la tabla es compartida con M02 (DEC-037).
        // RETURNING id: CancelarSolicitudesDeCargaPorRetiro necesita auditar
        // cada una por separado.
        List<Long> ids = jdbc.queryForList("""
                UPDATE empleados.solicitud_habilitacion
                   SET estado = 'CANCELADA_POR_RETIRO',
                       resuelta_en = now(),
                       motivo_resolucion = 'Cancelada automáticamente por el retiro del empleado (RN-14, CU-017)'
                 WHERE empleado_id = ?
                   AND tipo = 'CARGA_DE_DOCUMENTO'
                   AND estado IN ('VIGENTE', 'PENDIENTE_DE_APROBACION')
             RETURNING id
                """, Long.class, empleadoId.valor());
        return ids.stream().map(id -> porId(SolicitudDeCargaId.de(id)).orElseThrow()).toList();
    }

    private SolicitudDeCargaDeDocumento aDominio(SolicitudCargaDocumentoEntidad e) {
        return SolicitudDeCargaDeDocumento.rehidratar(
                SolicitudDeCargaId.de(e.getId()),
                EmpleadoId.de(e.getEmpleadoId()),
                PeriodoLaboralId.de(e.getPeriodoLaboralId()),
                e.getTipoDocumentoId() == null ? null : TipoDocumentoId.de(e.getTipoDocumentoId()),
                e.getNombreDocumento(),
                OrigenDeSolicitud.valueOf(e.getOrigen()),
                EstadoDeSolicitud.valueOf(e.getEstado()),
                e.getObservacion(),
                e.getMotivoEmpleado(),
                e.getMotivoResolucion(),
                e.getCreadaEn(),
                e.getResueltaEn(),
                e.getAtendidaEn());
    }
}
