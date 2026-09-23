package co.recuca.novedades.aplicacion.puerto;

import co.recuca.compartido.dominio.EmpleadoId;

import java.util.Optional;

/**
 * CU-042 · buscar empleado por cédula (subproceso «include», RF-AUS-02).
 *
 * <p>Puerto diminuto (DEC-066): M05 no depende de M02 para conocer una sola
 * cosa —a quién corresponde una cédula, y si está activo o retirado—;
 * {@code recuca-arranque} lo implementa contra {@code
 * EmpleadoRepositorio.porNumeroDeDocumento}, que ya resuelve exactamente
 * esta pregunta para CU-007 FE-01/FA-02 de M02.</p>
 */
public interface BusquedaDeEmpleadoActivo {

    Optional<Resultado> porCedula(String numeroDeDocumento);

    /**
     * @param retirado distingue FE-02 (retirado, «lo indica explícitamente») de
     *        un resultado activo; {@code Optional.empty()} en {@link #porCedula}
     *        es FE-01 (no encontrado entre los activos ni los retirados).
     */
    record Resultado(EmpleadoId id, String nombreCompleto, boolean retirado) {}
}
