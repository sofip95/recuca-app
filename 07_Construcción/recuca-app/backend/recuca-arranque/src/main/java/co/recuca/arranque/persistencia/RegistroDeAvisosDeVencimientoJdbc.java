package co.recuca.arranque.persistencia;

import co.recuca.compartido.dominio.RegistroDeAvisosDeVencimiento;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/**
 * Borrado en {@code compartido.aviso_vencimiento_emitido} (CU-029 paso 6).
 *
 * <p>JDBC directo, no JPA, por el mismo motivo que {@link AuditorJdbc}: la
 * tabla no tiene una entidad que gestionar en ningún contexto —es material
 * operativo compartido por cuatro módulos, no información de negocio de
 * ninguno de ellos— y aquí solo se necesita un {@code DELETE}. {@code
 * recuca_app} tiene privilegio {@code DELETE} sobre esta tabla desde V12,
 * segunda excepción declarada al criterio C6 junto con
 * {@code contrasena_anterior}.</p>
 */
@Component
public class RegistroDeAvisosDeVencimientoJdbc implements RegistroDeAvisosDeVencimiento {

    private static final String BORRADO = """
            DELETE FROM compartido.aviso_vencimiento_emitido
            WHERE entidad_tipo = ? AND entidad_id = ?
            """;

    private final JdbcTemplate jdbc;

    public RegistroDeAvisosDeVencimientoJdbc(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public void reiniciarPara(String entidadTipo, long entidadId) {
        jdbc.update(BORRADO, entidadTipo, entidadId);
    }
}
