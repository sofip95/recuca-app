package co.recuca.empleados.aplicacion.puerto;

import co.recuca.compartido.dominio.EmpleadoId;

/**
 * CU-008 FA-01 · corregir el correo de un empleado que todavía no ha iniciado
 * sesión, arrastrando el cambio a su cuenta de acceso.
 *
 * <h2>Por qué es un puerto aparte de {@link AccesoDelEmpleado}</h2>
 *
 * <p>{@link AccesoDelEmpleado} es una consulta diminuta: M02 le pregunta si el
 * empleado ya usó su cuenta, y con eso decide si el correo es editable. Esto es
 * una <b>orden</b>, y toca reglas de M01 —identificador de acceso, credencial
 * inicial, aviso de creación— que M02 no interpreta: solo dispara el mecanismo
 * que CU-003 FA-01 ya tiene escrito. Un puerto por asunto mantiene esa frontera
 * nítida y deja el adaptador de lectura como estaba.</p>
 *
 * <h2>Lo que el llamador garantiza</h2>
 *
 * <p>{@code EditarEmpleado} solo invoca esto cuando el correo <b>cambió</b> y el
 * empleado <b>no</b> ha iniciado sesión —si lo hizo, la edición ya falló antes
 * con {@code CORREO_INMUTABLE}, y este puerto no llega a llamarse—. Un empleado
 * sin cuenta es un estado válido (DEC-017): en ese caso no hay identidad de
 * acceso que corregir y la implementación no hace nada.</p>
 */
public interface CorreccionDeCorreoDeAcceso {

    /**
     * Si el empleado tiene cuenta: actualiza su identificador al nuevo correo,
     * reemite la credencial inicial <b>con fecha de emisión nueva</b> —para que
     * el plazo de caducidad de RN-20 vuelva a contar desde el aviso que sí llega
     * a su destinatario— y reenvía el aviso de creación (CU-003 paso 10:
     * dirección del sistema, usuario y obligación de cambiar la contraseña, sin
     * la contraseña). Si el empleado no tiene cuenta, no hace nada.
     *
     * <p>Se ejecuta <b>dentro de la transacción de {@code EditarEmpleado}</b>: si
     * el correo nuevo ya pertenece a otra cuenta, lanza
     * {@code CORREO_YA_ASOCIADO} y eso revierte la edición completa —el correo no
     * puede quedar aplicado en la ficha y rechazado en la cuenta—.</p>
     *
     * @param empleadoId  el empleado cuya ficha se acaba de editar
     * @param correoNuevo el correo ya normalizado que quedó en la ficha
     * @param actor       quién ejecuta la edición, para auditar la corrección
     */
    void corregirCorreoAntesDelPrimerIngreso(EmpleadoId empleadoId, String correoNuevo,
                                             ActorDeLaOperacion actor);
}
