package co.recuca.seguridad.aplicacion.puerto;

import co.recuca.compartido.dominio.EmpleadoId;

import java.util.Optional;

/**
 * Lo mínimo que M01 necesita saber del empleado para decidir sobre su cuenta.
 *
 * <p>Deliberadamente diminuto: tres campos. M01 no necesita la ficha —tiene más
 * de cuarenta campos— sino responder a dos preguntas, «¿está activo?» y «¿cuál
 * es su correo?». Un puerto que devolviera el empleado completo acoplaría el
 * contexto de seguridad a cada cambio del Anexo D.</p>
 *
 * <p>La dependencia queda invertida: M01 declara qué necesita y el adaptador, que
 * vive en la capa externa, sabe de dónde sacarlo. La flecha entre contextos
 * mantiene la dirección que declara Arquitectura.md §3.</p>
 */
public interface EstadoDelEmpleado {

    record Ficha(EmpleadoId id, boolean activo, String correo) {}

    Optional<Ficha> de(EmpleadoId empleadoId);
}
