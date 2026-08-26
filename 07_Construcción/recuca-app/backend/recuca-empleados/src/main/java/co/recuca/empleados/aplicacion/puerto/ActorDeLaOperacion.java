package co.recuca.empleados.aplicacion.puerto;

import co.recuca.compartido.dominio.CuentaAccesoId;

/**
 * Quién ejecuta la operación, con lo que el Anexo H exige de él.
 *
 * <p>El anexo pide en cada asiento «actor (cuenta, <b>rol</b> e <b>indicador de
 * cuenta de respaldo</b>)», y los tres campos por separado tienen sentido: el rol
 * permite leer la bitácora sin cruzarla con el estado actual de las cuentas —que
 * cambia—, y el indicador de respaldo marca el uso más delicado del sistema
 * (RF-USR-14, RF-USR-16).</p>
 *
 * <p>Pasar solo el identificador de la cuenta, como se hacía en el primer borrador
 * de M02, obligaba a dejar {@code rolActor} nulo y {@code conCuentaRespaldo} en
 * {@code false}. Lo segundo es peor que lo primero: si el administrador opera con
 * la cuenta de respaldo, un {@code false} codificado hace que la bitácora afirme
 * activamente que <b>no</b> lo hizo.</p>
 *
 * <p>Es un registro de M02 y no un tipo de M01 a propósito: si {@code
 * recuca-empleados} importara {@code CuentaAcceso}, dependería de
 * {@code recuca-seguridad} y la frontera entre contextos dejaría de existir.</p>
 */
public record ActorDeLaOperacion(CuentaAccesoId cuentaId, String rol, boolean conCuentaDeRespaldo) {

    /** Para procesos programados y para la puesta en marcha, donde no hay persona detrás. */
    public static final ActorDeLaOperacion SISTEMA = new ActorDeLaOperacion(null, null, false);

    public static ActorDeLaOperacion de(CuentaAccesoId cuentaId, String rol, boolean respaldo) {
        return new ActorDeLaOperacion(cuentaId, rol, respaldo);
    }
}
