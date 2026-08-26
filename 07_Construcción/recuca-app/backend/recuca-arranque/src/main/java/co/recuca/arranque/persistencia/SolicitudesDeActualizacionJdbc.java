package co.recuca.arranque.persistencia;

import co.recuca.compartido.dominio.EmpleadoId;
import co.recuca.empleados.aplicacion.puerto.SolicitudesDeActualizacion;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

/**
 * Cancelación por retiro de las solicitudes de actualización de datos (RN-14).
 *
 * <h2>Por qué filtra por tipo</h2>
 *
 * <p>{@code empleados.solicitud_habilitacion} la comparten dos contextos: la
 * columna {@code tipo} distingue {@code ACTUALIZACION_DE_DATOS}, que es de M02
 * (CU-011 a CU-014), de {@code CARGA_DE_DOCUMENTO}, que es de M03 (CU-022 a
 * CU-025). Cancelar las dos desde aquí funcionaría hoy —no hay nadie más que lo
 * haga— y se convertiría en una cancelación duplicada el día que M03 registre su
 * suscriptor, con dos módulos escribiendo sobre la misma fila.</p>
 *
 * <h2>Se cancela, no se elimina (RN-19)</h2>
 *
 * <p>{@code CANCELADA_POR_RETIRO} es un estado terminal, y la solicitud sigue
 * consultable en el histórico. El rol de la aplicación ni siquiera tiene
 * privilegio de {@code DELETE} sobre esta tabla, de modo que un borrado fallaría
 * en la base aunque alguien lo escribiera.</p>
 *
 * <h2>Los dos estados «en curso», no uno</h2>
 *
 * <p>Una solicitud está sin resolver tanto si el administrador ya la aprobó
 * ({@code VIGENTE}) como si el empleado la pidió y espera respuesta
 * ({@code PENDIENTE_DE_APROBACION}). Las dos hay que cancelarlas: CU-013 FE-01
 * dice que una solicitud pendiente cuyo titular fue retirado «ya figura como
 * cancelada por retiro y no admite resolución». Son exactamente los dos estados
 * que recoge el índice parcial {@code ix_solicitud_en_curso}, cuyo comentario en
 * la base cita esta cancelación en cascada.</p>
 */
@Repository
@Transactional
public class SolicitudesDeActualizacionJdbc implements SolicitudesDeActualizacion {

    private static final String EN_CURSO = """
             WHERE empleado_id = ?
               AND tipo = 'ACTUALIZACION_DE_DATOS'
               AND estado IN ('VIGENTE', 'PENDIENTE_DE_APROBACION')
            """;

    private final JdbcTemplate jdbc;

    public SolicitudesDeActualizacionJdbc(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    @Transactional(readOnly = true)
    public int enCursoDe(EmpleadoId empleadoId) {
        Integer cuantas = jdbc.queryForObject(
                "SELECT count(*) FROM empleados.solicitud_habilitacion" + EN_CURSO,
                Integer.class, empleadoId.valor());
        return cuantas == null ? 0 : cuantas;
    }

    @Override
    public int cancelarPorRetiro(EmpleadoId empleadoId) {
        // resuelta_en se diligencia porque la solicitud queda resuelta —de forma
        // automática y terminal—, no abandonada. Sin ese instante, el histórico no
        // podría decir cuándo dejó de estar en curso.
        return jdbc.update("""
                UPDATE empleados.solicitud_habilitacion
                   SET estado = 'CANCELADA_POR_RETIRO',
                       resuelta_en = now(),
                       motivo_resolucion = 'Cancelada automáticamente por el retiro del empleado (RN-14, CU-017)'
                """ + EN_CURSO, empleadoId.valor());
    }
}
