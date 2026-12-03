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
        boolean esNueva = solicitud.id().isEmpty();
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

        // Los campos se fijan SOLO al crear (DEC-132). `campos` es un Set<String>
        // final sin mutadores en el agregado: aprobar(), rechazar() y atender()
        // cambian estado, motivo y marcas de tiempo, nunca el alcance —DEC-098
        // depende de que el alcance de una solicitud ya creada sea fijo—. Volver a
        // asignar la colección aquí en cada guardado, también sobre una solicitud
        // existente cuyo contenido es idéntico, es lo que hacía que Hibernate
        // programara un `DELETE FROM solicitud_campo` antes de reinsertar: no
        // puede saber que la colección nueva es la misma que la que ya tiene
        // cargada, y `recuca_app` no tiene —ni debe tener (RN-19, criterio C6,
        // V12)— privilegio DELETE en una tabla de registro de negocio. El defecto
        // se manifestaba como 500 en CU-013 (aprobar, rechazar) y en CU-014 con
        // cambios; el guardado sin cambios no lo tocaba porque ni siquiera llega
        // a guardar() (ActualizarDatosPropios retorna antes).
        if (esNueva) {
            e.setCamposIds(identificadoresDe(solicitud.campos()));
        } else if (!e.getCamposIds().equals(identificadoresDe(solicitud.campos()))) {
            // Guardia que falla fuerte, no en silencio (DEC-132): si algún día un
            // caso de uso intentara cambiar el alcance de una solicitud ya creada,
            // mejor un error claro aquí que una colección que se queda desincronizada
            // sin que nadie lo note —la misma familia de fallo mudo de DEC-127/128/130.
            throw new IllegalStateException(
                    "Una solicitud existente no puede cambiar los campos que habilita "
                    + "(id " + e.getId() + "). Los campos son fijos desde que se crea "
                    + "(DEC-098, DEC-132); si esto se disparó, algo intentó reabrir el "
                    + "alcance de una solicitud, y eso es un error de programación, no "
                    + "un caso de negocio válido.");
        }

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

    @Override
    @Transactional(readOnly = true)
    public List<SolicitudDeActualizacion> vigentes() {
        return jpa.vigentes().stream().map(this::aDominio).toList();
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
