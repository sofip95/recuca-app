package co.recuca.arranque.persistencia;

import co.recuca.compartido.dominio.ConfiguracionDeAnticipacion;
import co.recuca.compartido.dominio.HitosDeAnticipacion;
import co.recuca.compartido.dominio.HitosDeAnticipacion.Hito;
import co.recuca.notificaciones.aplicacion.puerto.ConfiguracionDeAnticipacionRepositorio;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Lectura y escritura de {@code notificaciones.hito_anticipacion} (CU-121).
 *
 * <p>Implementa dos puertos con una sola consulta subyacente, mismo criterio
 * que {@code PeriodoLaboralVigenteDelEmpleadoAdaptador}: el puerto de solo
 * LECTURA que consumen documentos (M03) y contratos (M04) ({@link
 * ConfiguracionDeAnticipacion}, en {@code recuca-compartido}) y el de
 * lectura y escritura propio de M14 ({@link
 * ConfiguracionDeAnticipacionRepositorio}) leen la misma fila; solo el
 * segundo la escribe.</p>
 */
@Component
public class ConfiguracionDeAnticipacionJdbc implements ConfiguracionDeAnticipacion,
        ConfiguracionDeAnticipacionRepositorio {

    private static final String LECTURA = """
            SELECT cantidad, unidad FROM notificaciones.hito_anticipacion
            WHERE configuracion_id = 1 ORDER BY id
            """;

    private static final String BORRADO = "DELETE FROM notificaciones.hito_anticipacion WHERE configuracion_id = 1";

    private static final String INSERCION = """
            INSERT INTO notificaciones.hito_anticipacion (configuracion_id, cantidad, unidad) VALUES (1, ?, ?)
            """;

    private static final String MARCA_DE_CAMBIO =
            "UPDATE notificaciones.configuracion_anticipacion SET actualizada_en = now() WHERE id = 1";

    private final JdbcTemplate jdbc;

    public ConfiguracionDeAnticipacionJdbc(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public List<Hito> vigentes() {
        List<Hito> hitos = leer();
        // Solo puede pasar antes de que exista la fila sembrada por la
        // migración (V14); nunca por CU-121, que rechaza dejar la
        // configuración vacía (INV-CFG-01).
        return hitos.isEmpty() ? HitosDeAnticipacion.ESTANDAR : hitos;
    }

    @Override
    public List<Hito> leer() {
        return jdbc.query(LECTURA, (rs, i) -> new Hito(rs.getShort("cantidad"), rs.getString("unidad")));
    }

    @Override
    public void guardar(List<Hito> hitos) {
        jdbc.update(BORRADO);
        for (Hito hito : hitos) {
            jdbc.update(INSERCION, hito.cantidad(), hito.unidad());
        }
        jdbc.update(MARCA_DE_CAMBIO);
    }
}
