package co.recuca.compartido.auditoria;

/**
 * Puerto de auditoría. Lo implementa la capa de infraestructura escribiendo en
 * {@code compartido.registro_auditoria}.
 *
 * <p>No devuelve nada a propósito: quien audita no debe poder ramificar según
 * si el asiento se escribió. RN-07 no admite «se auditó salvo cuando falló».</p>
 *
 * <h2>Dos operaciones, porque hay dos clases de asiento (DEC-084)</h2>
 *
 * <p>La diferencia no es de comodidad sino de qué debe ocurrir cuando la
 * operación que se está auditando <b>falla</b>:</p>
 *
 * <ul>
 *   <li>{@link #registrar} escribe el asiento <b>en su propia transacción</b>, de
 *       modo que sobrevive al retroceso del caso de uso. Es lo que exige
 *       RF-USR-04 para los intentos de autenticación fallidos: esos casos de uso
 *       terminan lanzando una excepción, y con la transacción compartida el
 *       sistema no dejaría rastro justo de los intentos que más interesa
 *       vigilar.</li>
 *   <li>{@link #registrarConLaOperacion} escribe el asiento <b>dentro de la
 *       transacción en curso</b>, de modo que si la operación se retrocede, el
 *       asiento también. Es lo correcto para los hechos consumados: un asiento
 *       que dijera «empleado registrado» sobre una inserción que se retrocedió
 *       sería una afirmación falsa en una bitácora inalterable.</li>
 * </ul>
 *
 * <p><b>Y hay una razón técnica que no deja alternativa.</b>
 * {@code registro_auditoria.empleado_id} y {@code periodo_laboral_id} son claves
 * foráneas. Un asiento escrito en otra transacción <b>no ve</b> las filas que la
 * transacción en curso acaba de insertar y todavía no ha confirmado, de modo que
 * auditar el alta de un empleado con {@code REQUIRES_NEW} falla contra
 * {@code registro_auditoria_empleado_id_fkey}. No es un detalle de
 * configuración: es que un asiento sobre algo que aún no existe no puede
 * escribirse antes de que exista.</p>
 *
 * <p>La regla, entonces: <b>intentos y fallos, {@code registrar}; hechos
 * consumados dentro de una transacción, {@code registrarConLaOperacion}</b>.</p>
 */
public interface Auditor {

    /** Asiento en transacción propia: sobrevive al retroceso del caso de uso. */
    void registrar(AsientoAuditoria asiento);

    /**
     * Asiento dentro de la transacción en curso: se confirma o se retrocede con
     * ella, y puede referenciar filas que esa transacción acaba de crear.
     *
     * <p>Es {@code default} y delega para que las dobles de prueba que solo
     * acumulan asientos en memoria no tengan que distinguir: para ellas las dos
     * operaciones son la misma cosa, porque no hay transacción que las separe.</p>
     */
    default void registrarConLaOperacion(AsientoAuditoria asiento) {
        registrar(asiento);
    }
}
