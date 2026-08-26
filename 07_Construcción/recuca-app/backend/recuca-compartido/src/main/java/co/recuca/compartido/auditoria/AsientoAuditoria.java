package co.recuca.compartido.auditoria;

import co.recuca.compartido.dominio.CuentaAccesoId;
import co.recuca.compartido.dominio.EmpleadoId;
import co.recuca.compartido.dominio.PeriodoLaboralId;

import java.util.Objects;
import java.util.Optional;

/**
 * Un asiento de la bitácora (RN-07, Anexo H).
 *
 * <p><b>Prohibido absoluto:</b> ningún campo de este objeto puede contener una
 * contraseña, un hash de contraseña, un token de sesión ni una credencial, ni
 * siquiera cifrados. La bitácora se conserva de forma indefinida (DEC-014) y es
 * legible por el administrador; un secreto escrito aquí queda expuesto para
 * siempre y no hay borrado que lo repare, porque la tabla es de solo inserción.
 * Los constructores de {@code valorAnterior} y {@code valorNuevo} son el punto
 * donde ese error entraría, y por eso son los únicos campos con documentación
 * propia sobre qué NO poner en ellos.</p>
 */
public record AsientoAuditoria(
        AccionAuditable accion,
        ResultadoDeLaAccion resultado,
        String entidadTipo,
        Long entidadId,
        CuentaAccesoId cuentaAccesoId,
        String rolActor,
        boolean conCuentaRespaldo,
        EmpleadoId empleadoId,
        /** JSON del estado anterior. NUNCA contraseñas, hashes ni tokens. */
        String valorAnterior,
        /** JSON del estado nuevo. NUNCA contraseñas, hashes ni tokens. */
        String valorNuevo,
        String motivo,
        OrigenDelCambio origenCambio,
        String direccionOrigen,
        /**
         * Periodo laboral al que pertenece el hecho, cuando lo hay.
         *
         * <p>Lo exige CU-015 FA-01: el historial de un empleado que reingresó
         * cubre todos sus periodos «distinguiendo a cuál pertenece cada
         * registro» (RN-13). Sin esta columna diligenciada, los asientos del
         * vínculo anterior y los del actual aparecen mezclados y no hay forma de
         * separarlos, porque la fecha no basta: un asiento del día del reingreso
         * puede pertenecer a cualquiera de los dos.</p>
         *
         * <p>La columna existía en {@code compartido.registro_auditoria} desde el
         * MER y {@code AuditorJdbc} la insertaba siempre nula, con el comentario
         * «lo aportarán los módulos que lo tengan». M02 es ese módulo: es el que
         * introduce el periodo laboral (DEC-076).</p>
         *
         * <p>Nulo en todo lo que no cuelga de un vínculo: acceso, catálogos y
         * cuentas.</p>
         */
        PeriodoLaboralId periodoLaboralId) {

    public AsientoAuditoria {
        Objects.requireNonNull(accion, "La acción es obligatoria");
        Objects.requireNonNull(resultado, "El resultado es obligatorio");
    }

    public Optional<CuentaAccesoId> actor() {
        return Optional.ofNullable(cuentaAccesoId);
    }

    /**
     * Asiento sin periodo laboral, que es el caso de todo lo que no cuelga de un
     * vínculo: acceso, cuentas y catálogos.
     *
     * <p>Existe para que añadir la columna de CU-015 FA-01 no obligara a tocar
     * los treinta y tantos asientos de M01, ninguno de los cuales tiene periodo
     * que aportar. Un cambio mecánico sobre código ya probado es una de las
     * formas más fáciles de introducir un error silencioso en una bitácora.</p>
     */
    public AsientoAuditoria(AccionAuditable accion,
                            ResultadoDeLaAccion resultado,
                            String entidadTipo,
                            Long entidadId,
                            CuentaAccesoId cuentaAccesoId,
                            String rolActor,
                            boolean conCuentaRespaldo,
                            EmpleadoId empleadoId,
                            String valorAnterior,
                            String valorNuevo,
                            String motivo,
                            OrigenDelCambio origenCambio,
                            String direccionOrigen) {
        this(accion, resultado, entidadTipo, entidadId, cuentaAccesoId, rolActor,
                conCuentaRespaldo, empleadoId, valorAnterior, valorNuevo, motivo,
                origenCambio, direccionOrigen, null);
    }

    /** Constructor de conveniencia para los asientos que solo registran un hecho. */
    public static AsientoAuditoria de(AccionAuditable accion,
                                      ResultadoDeLaAccion resultado,
                                      String entidadTipo,
                                      Long entidadId) {
        return new AsientoAuditoria(accion, resultado, entidadTipo, entidadId,
                null, null, false, null, null, null, null, null, null, null);
    }
}
