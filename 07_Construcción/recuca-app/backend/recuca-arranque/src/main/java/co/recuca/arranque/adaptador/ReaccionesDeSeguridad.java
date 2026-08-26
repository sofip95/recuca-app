package co.recuca.arranque.adaptador;

import co.recuca.compartido.evento.EmpleadoReintegrado;
import co.recuca.compartido.evento.EmpleadoRetirado;
import co.recuca.seguridad.aplicacion.casodeuso.CrearCuentaDeEmpleado;
import co.recuca.seguridad.aplicacion.casodeuso.DeshabilitarCuentaPorRetiro;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/**
 * Conecta los eventos que publica M02 con los casos de uso de M01 que reaccionan a
 * ellos.
 *
 * <h2>Por qué esta clase vive en el módulo de arranque</h2>
 *
 * <p>Es el único que conoce a los dos contextos. Poner el {@code @EventListener}
 * dentro de {@code recuca-seguridad} obligaría a ese módulo a declarar Spring como
 * dependencia y a conocer el evento; ponerlo en {@code recuca-empleados} sería
 * peor todavía, porque tendría que conocer los casos de uso de seguridad. Con esta
 * clase aquí, M01 y M02 siguen sin saber el uno del otro y una regla de ArchUnit
 * lo comprueba en cada compilación.</p>
 *
 * <h2>Estos dos métodos NO capturan sus excepciones, y es la decisión central</h2>
 *
 * <p>Un {@code @EventListener} síncrono participa en la transacción del caso de uso
 * que publicó el evento. Si deja escapar una excepción, esa transacción se
 * revierte. Aquí se deja escapar <b>a propósito</b>, en los dos sentidos:</p>
 *
 * <ul>
 *   <li><b>Retiro.</b> {@code Arquitectura.md} §4: «un empleado retirado con su
 *       cuenta aún habilitada es un estado inválido del sistema, no un estado
 *       transitorio aceptable». Si la cuenta no se pudo deshabilitar, el retiro no
 *       debe quedar registrado, porque la persona seguiría pudiendo entrar
 *       (DEC-077).</li>
 *   <li><b>Reingreso.</b> El razonamiento es distinto y lleva al mismo sitio. Un
 *       reingresado con la cuenta deshabilitada no es un agujero de seguridad sino
 *       una molestia; lo que lo hace igual de grave es que <b>no hay forma de
 *       terminar la operación después</b>: CU-127 FE-01 rechaza reingresar a quien
 *       ya está activo, de modo que un reingreso a medias deja al administrador
 *       sin la vía que estaba usando. Revertir le devuelve una situación que puede
 *       volver a intentar (DEC-093).</li>
 * </ul>
 *
 * <p><b>La regla para los suscriptores que vengan.</b> M03, M05, M14 y M15 también
 * escucharán {@code EmpleadoRetirado}, y ellos <b>sí</b> deben capturar sus
 * excepciones, registrarlas y no dejarlas escapar: una carga de documento sin
 * cancelar o una firma pendiente son residuos subsanables, no un estado inválido,
 * y su fallo no puede impedir que se registre un retiro que ya ocurrió en la
 * realidad (RN-14, CU-017 paso 9).</p>
 */
@Component
public class ReaccionesDeSeguridad {

    private static final Logger log = LoggerFactory.getLogger(ReaccionesDeSeguridad.class);

    private final DeshabilitarCuentaPorRetiro deshabilitar;
    private final CrearCuentaDeEmpleado cuentas;

    public ReaccionesDeSeguridad(DeshabilitarCuentaPorRetiro deshabilitar,
                                 CrearCuentaDeEmpleado cuentas) {
        this.deshabilitar = deshabilitar;
        this.cuentas = cuentas;
    }

    /**
     * CU-004 · el retiro deshabilita la cuenta y cierra sus sesiones (RN-11,
     * RF-USR-11).
     *
     * <p>Es la conexión que llevaba meses sin hacerse:
     * {@code DeshabilitarCuentaPorRetiro} estaba escrito, probado y <b>nunca
     * ejecutado</b>, porque nadie publicaba el evento que lo dispara.</p>
     */
    @EventListener
    public void alRetirarseUnEmpleado(EmpleadoRetirado evento) {
        DeshabilitarCuentaPorRetiro.Resultado resultado =
                deshabilitar.ejecutar(evento.empleadoId(), evento.motivo());

        // Un empleado sin cuenta no es un error (DEC-017): se registra para que la
        // traza del retiro sea legible, no para señalar nada.
        log.info("Retiro del empleado {}: cuenta {} · sesiones cerradas {}",
                evento.empleadoId(),
                resultado.habiaCuenta() ? "deshabilitada" : "inexistente",
                resultado.sesionesCerradas());
    }

    /**
     * CU-003 FA-02 · el reingreso rehabilita la cuenta y reemite la credencial
     * inicial (RF-USR-12).
     *
     * <p>Si la persona nunca tuvo cuenta, no se le crea una: el reingreso
     * rehabilita el acceso que había, no lo concede (DEC-017). Esa decisión vive
     * en {@code rehabilitarPorReingreso}, dentro de M01, que es donde está la
     * regla.</p>
     */
    @EventListener
    public void alReintegrarseUnEmpleado(EmpleadoReintegrado evento) {
        cuentas.rehabilitarPorReingreso(evento.empleadoId())
                .ifPresentOrElse(
                        respuesta -> log.info(
                                "Reingreso del empleado {}: cuenta {} rehabilitada, "
                                + "credencial inicial reemitida",
                                evento.empleadoId(), respuesta.identificador()),
                        () -> log.info(
                                "Reingreso del empleado {}: no tenía cuenta de acceso, "
                                + "no se crea ninguna (DEC-017)", evento.empleadoId()));
    }
}
