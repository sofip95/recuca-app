package co.recuca.empleados.aplicacion.puerto;

import co.recuca.compartido.dominio.EmpleadoId;

/**
 * Las solicitudes de actualización de datos del empleado (CU-011 a CU-014), vistas
 * desde el retiro.
 *
 * <h2>Por qué CU-017 las toca directamente y no por el evento</h2>
 *
 * <p>{@code empleados.solicitud_habilitacion} es una tabla compartida entre dos
 * contextos: la columna {@code tipo} distingue {@code ACTUALIZACION_DE_DATOS},
 * que es de M02, de {@code CARGA_DE_DOCUMENTO}, que es de M03. RN-14 exige que el
 * retiro cancele las dos, pero <b>por vías distintas</b>:</p>
 *
 * <ul>
 *   <li>Las de <b>actualización de datos</b> son de M02. Cancelarlas es un efecto
 *       <b>interno</b> de CU-017, no consumo de un evento. Un módulo no se
 *       suscribe a su propio evento: lo publica.</li>
 *   <li>Las de <b>carga de documento</b> son de M03, que se suscribirá a
 *       {@code EmpleadoRetirado} cuando exista.</li>
 * </ul>
 *
 * <p>Ese reparto está en {@code Arquitectura.md} §4 y en el §5.1 del documento de
 * arranque de M02, y explica por qué este puerto filtra por tipo en lugar de
 * cancelarlo todo: cancelar las de M03 desde aquí funcionaría hoy —no hay nadie
 * más que lo haga— y se convertiría en una cancelación duplicada el día que M03
 * registre su suscriptor, con dos módulos escribiendo sobre la misma fila.</p>
 *
 * <p><b>Ninguna solicitud se elimina</b>, cualquiera sea su desenlace (RN-19).
 * {@code CANCELADA_POR_RETIRO} es un estado terminal, no un borrado, y la
 * solicitud sigue consultable en el histórico.</p>
 */
public interface SolicitudesDeActualizacion {

    /**
     * Cuántas solicitudes de actualización tiene el empleado sin resolver.
     *
     * <p>Lo pide CU-017 paso 4: «el sistema advierte qué procesos en curso se
     * cancelarán y solicita confirmación». Sin este número, la advertencia sería
     * genérica y el administrador confirmaría sin saber qué está perdiendo.</p>
     */
    int enCursoDe(EmpleadoId empleadoId);

    /**
     * Cancela por retiro las que estén en curso y devuelve cuántas fueron.
     *
     * <p>El número vuelve al administrador en la confirmación de CU-017 paso 9:
     * «el sistema confirma e informa del resultado de las cancelaciones».</p>
     */
    int cancelarPorRetiro(EmpleadoId empleadoId);
}
