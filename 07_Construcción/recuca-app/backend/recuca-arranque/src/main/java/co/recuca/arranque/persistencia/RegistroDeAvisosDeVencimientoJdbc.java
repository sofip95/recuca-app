package co.recuca.arranque.persistencia;

import co.recuca.compartido.dominio.RegistroDeAvisosDeVencimiento;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/**
 * Lectura y escritura de {@code compartido.aviso_vencimiento_emitido}
 * (CU-029 paso 6, CU-030 paso 4).
 *
 * <p>JDBC directo, no JPA, por el mismo motivo que {@link AuditorJdbc}: la
 * tabla no tiene una entidad que gestionar en ningún contexto —es material
 * operativo compartido por cuatro módulos, no información de negocio de
 * ninguno de ellos. {@code recuca_app} tiene privilegio {@code DELETE} sobre
 * esta tabla desde V12 (segunda excepción declarada al criterio C6, junto con
 * {@code contrasena_anterior}), además de sus privilegios ordinarios de
 * {@code INSERT} y {@code SELECT}.</p>
 */
@Component
public class RegistroDeAvisosDeVencimientoJdbc implements RegistroDeAvisosDeVencimiento {

    private static final String BORRADO = """
            DELETE FROM compartido.aviso_vencimiento_emitido
            WHERE entidad_tipo = ? AND entidad_id = ?
            """;

    /**
     * {@code ON CONFLICT DO NOTHING} sobre {@code uq_aviso_emitido}: si el
     * aviso ya existía, la sentencia no inserta nada y {@code update} devuelve
     * cero filas afectadas, que es la señal de «ya emitido» sin una consulta
     * previa separada.
     */
    private static final String INTENTO_DE_EMISION = """
            INSERT INTO compartido.aviso_vencimiento_emitido
                (entidad_tipo, entidad_id, hito_cantidad, hito_unidad)
            VALUES (?, ?, ?, ?)
            ON CONFLICT (entidad_tipo, entidad_id, hito_cantidad, hito_unidad) DO NOTHING
            """;

    private final JdbcTemplate jdbc;

    public RegistroDeAvisosDeVencimientoJdbc(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public void reiniciarPara(String entidadTipo, long entidadId) {
        jdbc.update(BORRADO, entidadTipo, entidadId);
    }

    @Override
    public boolean intentarEmitir(String entidadTipo, long entidadId, short hitoCantidad, String hitoUnidad) {
        int filas = jdbc.update(INTENTO_DE_EMISION, entidadTipo, entidadId, hitoCantidad, hitoUnidad);
        return filas > 0;
    }
}
