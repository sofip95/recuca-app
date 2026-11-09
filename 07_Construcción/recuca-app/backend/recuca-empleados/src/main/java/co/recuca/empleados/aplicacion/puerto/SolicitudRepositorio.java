package co.recuca.empleados.aplicacion.puerto;

import co.recuca.compartido.dominio.EmpleadoId;
import co.recuca.empleados.dominio.SolicitudDeActualizacion;
import co.recuca.empleados.dominio.SolicitudId;

import java.util.List;
import java.util.Optional;

/**
 * Persistencia de las solicitudes de actualización de datos (CU-011 a CU-014).
 *
 * <p><b>Solo las de tipo {@code ACTUALIZACION_DE_DATOS}.</b>
 * {@code empleados.solicitud_habilitacion} guarda también las de carga de
 * documento, que son de M03 (DEC-037): el adaptador filtra por tipo en todas las
 * consultas y lo fija al insertar. Sin ese filtro, la bandeja del administrador
 * mezclaría dos módulos y CU-013 podría aprobar una solicitud cuyo flujo no es
 * el suyo.</p>
 *
 * <p><b>No hay operación de borrado</b>, y no es un olvido: RN-19 lo prohíbe y el
 * rol {@code recuca_app} no tiene privilegio de {@code DELETE} sobre esta tabla.
 * La cancelación por retiro tampoco está aquí: la ejecuta
 * {@link SolicitudesDeActualizacion}, en bloque y sobre todas las del empleado,
 * porque es un efecto del retiro y no la decisión de una solicitud concreta.</p>
 */
public interface SolicitudRepositorio {

    SolicitudDeActualizacion guardar(SolicitudDeActualizacion solicitud);

    Optional<SolicitudDeActualizacion> porId(SolicitudId id);

    /**
     * Las del empleado que todavía pueden cambiar de estado: vigentes y
     * pendientes de aprobación.
     *
     * <p>Es la consulta de las dos comprobaciones de duplicado —CU-011 FE-01 y
     * CU-012 FE-01— y también la que responde «¿qué puedo editar?» en el perfil
     * del empleado. Las dos preguntas son la misma, y por eso es un solo
     * método.</p>
     */
    List<SolicitudDeActualizacion> enCursoDe(EmpleadoId empleadoId);

    /**
     * Todas las del empleado, de la más reciente a la más antigua.
     *
     * <p>Incluye las rechazadas y las canceladas: RN-19 las conserva y el
     * criterio de aceptación 2 de CU-013 exige que el rechazo «quede
     * consultable», lo que sería imposible si la consulta las omitiera.</p>
     */
    List<SolicitudDeActualizacion> historialDe(EmpleadoId empleadoId);

    /** La bandeja del administrador: lo que espera decisión (CU-013 paso 1). */
    List<SolicitudDeActualizacion> pendientesDeAprobacion();

    /**
     * Todas las vigentes, de cualquier empleado: lo que el empleado todavía
     * no ha atendido (CU-014) porque ya fue habilitado. Alimenta la alerta de
     * solicitud atrasada (ampliación de CU-013/CU-030), mismo motivo que
     * {@code SolicitudDeCargaRepositorio.vigentes()} en M03.
     */
    List<SolicitudDeActualizacion> vigentes();
}
