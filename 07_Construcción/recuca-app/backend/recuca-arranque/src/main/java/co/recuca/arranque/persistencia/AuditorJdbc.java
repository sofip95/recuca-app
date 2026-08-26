package co.recuca.arranque.persistencia;

import co.recuca.compartido.auditoria.AsientoAuditoria;
import co.recuca.compartido.auditoria.Auditor;
import co.recuca.compartido.dominio.CuentaAccesoId;
import co.recuca.compartido.dominio.EmpleadoId;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * Escritura en {@code compartido.registro_auditoria}.
 *
 * <p>Se usa JDBC directo y no JPA porque la tabla está particionada y es de solo
 * inserción: no hay entidad que gestionar en un contexto de persistencia, no hay
 * actualizaciones que rastrear y la clave primaria es compuesta
 * {@code (id, ocurrido_en)}, que JPA obligaría a modelar con una clase de clave
 * embebida sin ganar nada a cambio.</p>
 *
 * <p><b>{@code REQUIRES_NEW} es deliberado</b> en {@link #registrar}. El asiento
 * se escribe en su propia transacción para que un fallo posterior del caso de uso
 * no lo arrastre en el retroceso. El caso concreto que esto resuelve: RF-USR-04
 * exige registrar los intentos de autenticación fallidos, y esos casos de uso
 * terminan lanzando una excepción. Con la transacción compartida, la excepción
 * retrocedería también el asiento y el sistema no dejaría rastro justo de los
 * intentos que más interesa vigilar.</p>
 *
 * <p><b>Y por eso hace falta la segunda operación</b>, {@link
 * #registrarConLaOperacion} (DEC-084). {@code empleado_id} y
 * {@code periodo_laboral_id} son claves foráneas, y una transacción nueva no ve
 * las filas que la transacción en curso todavía no ha confirmado: auditar el alta
 * de un empleado con {@code REQUIRES_NEW} falla contra
 * {@code registro_auditoria_empleado_id_fkey}. Apareció al construir CU-007 y no
 * antes porque M01 nunca creaba un empleado: auditaba cuentas sobre empleados que
 * ya existían.</p>
 *
 * <p><b>Deuda conocida de M01, escrita aquí para que no se pierda.</b> Los
 * asientos de <i>éxito</i> de M01 —cuenta creada, contraseña modificada— siguen
 * usando {@code registrar}, de modo que sobrevivirían al retroceso de su propio
 * caso de uso y afirmarían un hecho que no ocurrió. No se cambia en esta tanda
 * porque tocar treinta y tantas llamadas ya probadas es un cambio mecánico sobre
 * una bitácora, que es donde un error pasa inadvertido; queda como revisión
 * pendiente y con la regla ya escrita en {@link Auditor}.</p>
 */
@Component
public class AuditorJdbc implements Auditor {

    private static final String INSERCION = """
            INSERT INTO compartido.registro_auditoria
                (ocurrido_en, cuenta_acceso_id, rol_actor, con_cuenta_respaldo, accion,
                 entidad_tipo, entidad_id, empleado_id, periodo_laboral_id,
                 valor_anterior, valor_nuevo, resultado, motivo, origen_cambio, direccion_origen)
            VALUES (now(), ?, ?, ?, ?, ?, ?, ?, ?, ?::jsonb, ?::jsonb, ?, ?, ?, ?::inet)
            """;

    private final JdbcTemplate jdbc;

    public AuditorJdbc(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void registrar(AsientoAuditoria a) {
        insertar(a);
    }

    /**
     * Asiento dentro de la transacción en curso (DEC-084).
     *
     * <p>{@code REQUIRED} y no {@code MANDATORY}: si algún día se llamara sin
     * transacción abierta, {@code MANDATORY} lanzaría una excepción y haría fallar
     * la operación auditada. Un asiento que se escribe solo es mejor que una
     * operación que se cae por no poder auditarse dentro de una transacción que
     * nadie abrió.</p>
     */
    @Override
    @Transactional(propagation = Propagation.REQUIRED)
    public void registrarConLaOperacion(AsientoAuditoria a) {
        insertar(a);
    }

    private void insertar(AsientoAuditoria a) {
        jdbc.update(INSERCION,
                a.actor().map(CuentaAccesoId::valor).orElse(null),
                a.rolActor(),
                a.conCuentaRespaldo(),
                a.accion().literal(),
                a.entidadTipo(),
                a.entidadId(),
                a.empleadoId() == null ? null : a.empleadoId().valor(),
                // CU-015 FA-01: distingue a qué vínculo pertenece cada asiento
                // cuando el empleado reingresó (RN-13). M02 es el módulo que lo
                // aporta, porque es el que introduce el periodo laboral.
                a.periodoLaboralId() == null ? null : a.periodoLaboralId().valor(),
                a.valorAnterior(),
                a.valorNuevo(),
                a.resultado().name(),
                a.motivo(),
                a.origenCambio() == null ? null : a.origenCambio().name(),
                a.direccionOrigen());
    }
}
