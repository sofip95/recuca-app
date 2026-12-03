package co.recuca.firma.aplicacion.puerto;

import co.recuca.compartido.dominio.CuentaAccesoId;

import java.util.Optional;

/**
 * Lo mínimo que M15 necesita saber de una cuenta para decidir si puede ser
 * firmante (CU-122 FE-01/FE-02).
 *
 * <p>Se consulta por {@link CuentaAccesoId}, no por un identificador de
 * empleado: el administrador también firma (CU-123 FA-02) y su cuenta puede
 * no tener empleado asociado. Puerto diminuto (DEC-066), mismo espíritu que
 * {@code EstadoDelEmpleado} de M01: una sola pregunta, «¿puede firmar, y con
 * qué correo se le notifica?», no la ficha completa.</p>
 */
public interface EstadoDelFirmante {

    /**
     * @param activo combina que la cuenta esté habilitada y, cuando tiene
     *               empleado asociado, que ese empleado esté activo (RN-11):
     *               un empleado retirado no puede ser firmante aunque su
     *               cuenta no se haya deshabilitado todavía.
     */
    record Ficha(CuentaAccesoId id, boolean activo, String correo) {}

    Optional<Ficha> de(CuentaAccesoId cuentaId);
}
