package co.recuca.arranque.persistencia;

import co.recuca.compartido.dominio.EmpleadoId;
import co.recuca.compartido.dominio.PeriodoLaboralId;
import co.recuca.compartido.dominio.ReglaDeNegocioViolada;
import co.recuca.empleados.aplicacion.puerto.SolicitudRepositorio;
import co.recuca.empleados.dominio.EstadoDeSolicitud;
import co.recuca.empleados.dominio.OrigenDeSolicitud;
import co.recuca.empleados.dominio.SolicitudDeActualizacion;
import co.recuca.empleados.dominio.SolicitudId;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Persistencia de las solicitudes de actualización de datos (CU-011 a CU-014).
 *
 * <h2>Códigos fuera, identificadores dentro</h2>
 *
 * <p>El dominio trabaja con los códigos de campo —{@code celular},
 * {@code eps}— porque son los mismos que devuelve {@code Empleado.comoCampos()},
 * y comparar códigos con códigos es lo que hace comprobable CU-014 FE-02. La
 * base, en cambio, guarda claves foráneas a {@code campo_empleado}. La traducción
 * ocurre aquí, en los dos sentidos, y en ningún otro sitio.</p>
 *
 * <p><b>Un código que no está en el catálogo es un error, no una fila que se
 * omite.</b> Silenciarlo produciría una solicitud que habilita menos campos de
 * los que su creador marcó, y nadie se enteraría hasta que el empleado no pudiera
 * editar uno de ellos.</p>
 *
 * <h2>El orden de los campos al releer</h2>
 *
 * <p>{@code solicitud_campo} no tiene columna de orden y no la necesita: al
 * rehidratar se ordenan por {@code campo_empleado.orden}, que es el orden de
 * presentación del Anexo D. Es más estable que el orden en que se marcaron —dos
 * solicitudes con los mismos campos se ven igual— y es el que la pantalla usa de
 * todas formas.</p>
 */
@Repository
@Transactional
public class SolicitudAdaptador implements SolicitudRepositorio {

    private final SolicitudJpa jpa;
    private final CampoEmpleadoJpa campos;

    public SolicitudAdaptador(SolicitudJpa jpa, CampoEmpleadoJpa campos) {
        this.jpa = jpa;
        this.campos = campos;
    }

    @Override
    public SolicitudDeActualizacion guardar(SolicitudDeActualizacion solicitud) {
        SolicitudHabilitacionEntidad e = solicitud.id()
                .flatMap(id -> jpa.findById(id.valor()))
                .orElseGet(SolicitudHabilitacionEntidad::new);

        e.setEmpleadoId(solicitud.empleadoId().valor());
        e.setPeriodoLaboralId(solicitud.periodoLaboralId().valor());
        e.setOrigen(solicitud.origen().name());
        e.setEstado(solicitud.estado().name());
        e.setObservacion(solicitud.observacion().orElse(null));
        e.setMotivoEmpleado(solicitud.motivoEmpleado().orElse(null));
        e.setMotivoResolucion(solicitud.motivoResolucion().orElse(null));
        e.setCreadaEn(solicitud.creadaEn());
        e.setResueltaEn(solicitud.resueltaEn().orElse(null));
        e.setAtendidaEn(solicitud.atendidaEn().orElse(null));
        e.setCamposIds(identificadoresDe(solicitud.campos()));

        // saveAndFlush y no save: sin el vaciado, la violación de
        // ck_solicitud_origen_estado —una solicitud del administrador en espera de
        // aprobación— no saldría aquí sino al cerrar la transacción, fuera del
        // manejador que sabe traducirla a un mensaje.
        return aDominio(jpa.saveAndFlush(e));
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<SolicitudDeActualizacion> porId(SolicitudId id) {
        return jpa.deActualizacion(id.valor()).map(this::aDominio);
    }

    @Override
    @Transactional(readOnly = true)
    public List<SolicitudDeActualizacion> enCursoDe(EmpleadoId empleadoId) {
        return jpa.enCursoDe(empleadoId.valor()).stream().map(this::aDominio).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<SolicitudDeActualizacion> historialDe(EmpleadoId empleadoId) {
        return jpa.historialDe(empleadoId.valor()).stream().map(this::aDominio).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<SolicitudDeActualizacion> pendientesDeAprobacion() {
        return jpa.pendientesDeAprobacion().stream().map(this::aDominio).toList();
    }

    /** Códigos → identificadores del catálogo, exigiendo que todos existan. */
    private Set<Long> identificadoresDe(Collection<String> codigos) {
        Map<String, Long> porCodigo = new LinkedHashMap<>();
        campos.todosOrdenados().forEach(c -> porCodigo.put(c.getCodigo(), c.getId()));

        Set<Long> ids = new LinkedHashSet<>();
        for (String codigo : codigos) {
            Long id = porCodigo.get(codigo);
            if (id == null) {
                throw new ReglaDeNegocioViolada("CAMPO_INEXISTENTE",
                        "El campo «" + codigo + "» no está en el catálogo de campos del "
                        + "empleado (RF-EMP-14).");
            }
            ids.add(id);
        }
        return ids;
    }

    /** Identificadores → códigos, en el orden de presentación del Anexo D. */
    private List<String> codigosDe(Set<Long> ids) {
        return campos.todosOrdenados().stream()
                .filter(c -> ids.contains(c.getId()))
                .map(CampoEmpleadoEntidad::getCodigo)
                .toList();
    }

    private SolicitudDeActualizacion aDominio(SolicitudHabilitacionEntidad e) {
        return SolicitudDeActualizacion.rehidratar(
                SolicitudId.de(e.getId()),
                EmpleadoId.de(e.getEmpleadoId()),
                PeriodoLaboralId.de(e.getPeriodoLaboralId()),
                OrigenDeSolicitud.valueOf(e.getOrigen()),
                EstadoDeSolicitud.valueOf(e.getEstado()),
                codigosDe(e.getCamposIds()),
                e.getObservacion(),
                e.getMotivoEmpleado(),
                e.getMotivoResolucion(),
                e.getCreadaEn(),
                e.getResueltaEn(),
                e.getAtendidaEn());
    }
}
