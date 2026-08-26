package co.recuca.seguridad.aplicacion.puerto;

import co.recuca.compartido.dominio.EmpleadoId;
import co.recuca.seguridad.dominio.ContrasenaEnClaro;

/**
 * Fuente de la credencial inicial y del documento del titular.
 *
 * <p>RF-USR-13 fija que la credencial inicial es el número de cédula del
 * empleado, dato que pertenece al contexto de empleados. Este puerto existe para
 * que M01 lo obtenga sin depender del módulo de empleados: la dependencia se
 * invierte y la dirección de la flecha entre contextos sigue siendo la que
 * declara Arquitectura.md §3.</p>
 */
public interface ProveedorDeCredencialesIniciales {

    /** Número de documento del empleado, que hace las veces de credencial inicial. */
    ContrasenaEnClaro credencialInicialDe(EmpleadoId empleadoId);

    /**
     * Documento del titular, para la regla de RF-USR-08 que prohíbe usarlo como
     * contraseña. Vacío en la cuenta de respaldo, que no tiene titular.
     */
    java.util.Optional<String> documentoDelTitular(EmpleadoId empleadoId);
}
