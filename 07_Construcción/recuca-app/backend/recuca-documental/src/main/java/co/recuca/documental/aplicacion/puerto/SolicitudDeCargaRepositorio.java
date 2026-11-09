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

    /**
     * Todas las vigentes, de cualquier empleado: lo que el empleado todavía
     * no ha atendido (CU-023) porque ya fue habilitado. Alimenta la alerta de
     * solicitud atrasada (ampliación de CU-025/CU-030): sin esta consulta,
     * nada en el sistema sabe «qué sigue esperando una acción del empleado»
     * fuera de la bandeja de un empleado concreto.
     */
    List<SolicitudDeCargaDeDocumento> vigentes();

    /**
     * RN-14 · cancela por retiro las que estén en curso (vigentes y pendientes
     * de aprobación) y devuelve las que fueron canceladas.
     *
     * <p>M03 se suscribe a {@code EmpleadoRetirado} para esto —era el
     * suscriptor que {@code SolicitudesDeActualizacion} de M02 documentaba
     * como «cuando exista»—: cancelarlas aquí y no desde CU-017 directamente
     * es lo que evita que M02 dependa de M03 (Arquitectura.md §3, §4).</p>
     *
     * <p>Devuelve la lista, no un conteo: {@code
     * CancelarSolicitudesDeCargaPorRetiro} audita cada una con {@code
     * SOLICITUD_CANCELADA_POR_RETIRO} (literal del Anexo H transcrito desde
     * el principio y nunca emitido hasta esta tanda), y para eso necesita el
     * identificador de cada una, no solo cuántas fueron.</p>
     */
    List<SolicitudDeCargaDeDocumento> cancelarPorRetiro(EmpleadoId empleadoId);
}
