package co.recuca.empleados.aplicacion.puerto;

import co.recuca.compartido.dominio.EmpleadoId;
import co.recuca.empleados.dominio.Empleado;
import co.recuca.empleados.dominio.EstadoDelEmpleado;

import java.util.Optional;

/** Puerto de persistencia de la ficha del empleado (CU-007, CU-008). */
public interface EmpleadoRepositorio {

    /**
     * Inserta o actualiza la ficha y devuelve el agregado con su identificador.
     *
     * <p>El adaptador es responsable de cifrar y descifrar los hábitos de vida y
     * salud: es dato de salud y su columna es {@code bytea} (criterio C10). El
     * dominio lo maneja en claro y no sabe nada de claves.</p>
     */
    Empleado guardar(Empleado empleado);

    Optional<Empleado> porId(EmpleadoId id);

    /**
     * Lo mínimo para resolver CU-007 FE-01 y FA-02 antes de intentar la inserción.
     *
     * <p>Devuelve el estado y no un booleano porque los dos flujos <b>difieren
     * según él</b>: si la cédula pertenece a un empleado activo, el registro se
     * rechaza (FE-01); si pertenece a uno retirado, no se rechaza sino que se
     * ofrece el reingreso (FA-02, CU-127). Sin el estado, el caso de uso no puede
     * elegir entre las dos.</p>
     *
     * <p>Es la única consulta previa a una inserción de todo M02, y por eso lleva
     * justificación: la regla general es dejar que la restricción de la base
     * rechace y traducir su nombre, sin consultar antes (así lo hace CU-131 con
     * {@code uq_cargo_nombre}). Aquí no basta, porque {@code uq_empleado_identidad}
     * dice «ya existe» y no «ya existe, y está retirado». {@code
     * uq_empleado_identidad} sigue siendo la última palabra ante una carrera entre
     * dos registros simultáneos.</p>
     */
    Optional<FichaExistente> porNumeroDeDocumento(String numeroDeDocumento);

    /** Lo justo para decidir entre FE-01 y FA-02. */
    record FichaExistente(EmpleadoId id, EstadoDelEmpleado estado, String nombreCompleto) {}
}
