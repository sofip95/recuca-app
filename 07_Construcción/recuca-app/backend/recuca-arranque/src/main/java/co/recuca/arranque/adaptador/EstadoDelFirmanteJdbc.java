package co.recuca.arranque.adaptador;

import co.recuca.compartido.dominio.CuentaAccesoId;
import co.recuca.firma.aplicacion.puerto.EstadoDelFirmante;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

/**
 * Resuelve el puerto {@link EstadoDelFirmante} con una consulta de solo
 * lectura, igual que {@link EstadoDelEmpleadoJdbc} resuelve el análogo de M01.
 *
 * <p>{@code correo} sale de {@code cuenta_acceso.identificador_acceso} y no
 * de {@code empleado.correo}: por DEC-015 el identificador de acceso de un
 * empleado <b>es</b> su correo, y así la consulta funciona igual para la
 * cuenta administradora, que no tiene empleado asociado y cuyo
 * identificador no necesariamente es un correo de empleado. {@code activo}
 * exige que la cuenta esté habilitada y, cuando tiene empleado asociado, que
 * ese empleado también esté activo (RN-11): un empleado retirado no puede
 * ser firmante aunque, por alguna ventana de tiempo, su cuenta no se haya
 * deshabilitado todavía.</p>
 */
@Component
@Transactional(readOnly = true)
public class EstadoDelFirmanteJdbc implements EstadoDelFirmante {

    private static final String CONSULTA = """
            SELECT ca.id,
                   (ca.estado = 'HABILITADA' AND (e.id IS NULL OR e.estado = 'ACTIVO')) AS activo,
                   ca.identificador_acceso::text AS correo
            FROM seguridad.cuenta_acceso ca
            LEFT JOIN empleados.empleado e ON e.id = ca.empleado_id
            WHERE ca.id = ?
            """;

    private final JdbcTemplate jdbc;

    public EstadoDelFirmanteJdbc(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public Optional<Ficha> de(CuentaAccesoId cuentaId) {
        return jdbc.query(CONSULTA,
                (rs, n) -> new Ficha(CuentaAccesoId.de(rs.getLong("id")),
                        rs.getBoolean("activo"), rs.getString("correo")),
                cuentaId.valor()).stream().findFirst();
    }
}
