package co.recuca.documental.aplicacion.puerto;

import co.recuca.compartido.dominio.EmpleadoId;
import co.recuca.documental.dominio.SolicitudDeCargaDeDocumento;
import co.recuca.documental.dominio.SolicitudDeCargaId;

import java.util.List;
import java.util.Optional;

/**
 * Persistencia de las solicitudes de carga de documento (CU-022 a CU-025).
 *
 * <p><b>Solo las de tipo {@code CARGA_DE_DOCUMENTO}.</b> {@code
 * empleados.solicitud_habilitacion} guarda también las de actualización de
 * datos de M02: el adaptador filtra por tipo en todas las consultas y lo fija
 * al insertar, igual que {@code SolicitudRepositorio} de M02 filtra por el
 * suyo (DEC-037).</p>
 *
 * <p><b>No hay operación de borrado</b> (RN-19).</p>
 */
public interface SolicitudDeCargaRepositorio {

    SolicitudDeCargaDeDocumento guardar(SolicitudDeCargaDeDocumento solicitud);

    Optional<SolicitudDeCargaDeDocumento> porId(SolicitudDeCargaId id);

    /** Las del empleado que todavía pueden cambiar de estado: vigentes y pendientes de aprobación. */
    List<SolicitudDeCargaDeDocumento> enCursoDe(EmpleadoId empleadoId);

    /** Todas las del empleado, de la más reciente a la más antigua. Incluye rechazadas y canceladas (RN-19). */
    List<SolicitudDeCargaDeDocumento> historialDe(EmpleadoId empleadoId);

    /** La bandeja del administrador: lo que espera decisión (CU-025 paso 1). */
    List<SolicitudDeCargaDeDocumento> pendientesDeAprobacion();
}
