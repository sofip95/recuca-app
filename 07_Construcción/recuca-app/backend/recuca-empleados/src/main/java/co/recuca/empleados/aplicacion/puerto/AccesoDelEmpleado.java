package co.recuca.empleados.aplicacion.puerto;

import co.recuca.compartido.dominio.EmpleadoId;

import java.util.Optional;

/**
 * Lo único que M02 necesita saber del contexto de seguridad sobre un empleado.
 *
 * <h2>Por qué existe un puerto para tan poco</h2>
 *
 * <p>Dos casos de uso de M02 necesitan un dato que vive en
 * {@code seguridad.cuenta_acceso}, que es del contexto de M01:</p>
 *
 * <ul>
 *   <li><b>CU-008 FE-01</b> bloquea el correo «si el empleado ya realizó su primer
 *       inicio de sesión» (RF-USR-01, DEC-017).</li>
 *   <li><b>CU-009 paso 3</b> muestra, entre los bloques del periodo vigente, el
 *       estado de la cuenta de acceso.</li>
 * </ul>
 *
 * <p>{@code recuca-empleados} no puede depender de {@code recuca-seguridad}: lo
 * prohíbe {@code Arquitectura.md} §3 y lo comprueba una regla de ArchUnit. Es
 * exactamente el «puerto diminuto entre contextos» de <b>DEC-066</b>: se pide el
 * dato concreto que hace falta, no la cuenta entera. Si el puerto devolviera
 * {@code CuentaAcceso}, M02 acabaría tomando decisiones sobre roles, bloqueos y
 * credenciales, que son reglas de M01.</p>
 *
 * <p><b>Un empleado sin cuenta es un estado válido y frecuente</b> (DEC-017): la
 * cuenta la crea CU-003 como paso independiente. Por eso el resultado es
 * {@link Optional} y no un registro con banderas.</p>
 */
public interface AccesoDelEmpleado {

    /** El resumen de la cuenta del empleado, si la tiene. */
    Optional<ResumenDeCuenta> resumenDe(EmpleadoId empleadoId);

    /**
     * Si el empleado ya realizó su primer inicio de sesión (CU-008 FE-01).
     *
     * <p><b>Sin cuenta es {@code false}</b>, y no es un detalle: significa que su
     * correo sigue siendo corregible, que es lo que CU-008 FA-01 describe. Un
     * empleado que tiene cuenta pero nunca entró está en la misma situación.</p>
     */
    default boolean yaInicioSesionAlgunaVez(EmpleadoId empleadoId) {
        return resumenDe(empleadoId).map(ResumenDeCuenta::yaInicioSesion).orElse(false);
    }

    /**
     * Lo mínimo de la cuenta que M02 puede mostrar.
     *
     * <p>Ni el identificador de acceso ni el rol ni el estado de bloqueo: el
     * primero ya está en la ficha —es el correo— y los otros dos son reglas de
     * M01 que CU-009 no tiene por qué interpretar.</p>
     */
    record ResumenDeCuenta(String estado, boolean yaInicioSesion) {}
}
