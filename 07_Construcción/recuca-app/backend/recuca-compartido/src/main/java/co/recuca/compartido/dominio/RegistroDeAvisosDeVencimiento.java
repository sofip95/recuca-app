package co.recuca.compartido.dominio;

/**
 * Registro de qué avisos de anticipación ya se emitieron sobre un elemento
 * sujeto a vencimiento ({@code compartido.aviso_vencimiento_emitido},
 * RF-NOT-07, DEC-028, DEC-045).
 *
 * <p>Vive en {@code recuca-compartido}, igual que {@link AlmacenDeArchivos}:
 * la tabla sirve a cuatro contextos —documentos, contratos, licencias de
 * conducción y exámenes médicos— y replicar este puerto por contexto
 * duplicaría cuatro veces el mismo motor de vencimientos (Arquitectura.md,
 * «un solo motor de vencimientos, parametrizado por tipo de objeto»).</p>
 *
 * <p>{@code entidadTipo} es siempre el literal exacto de {@code
 * ck_aviso_entidad} ({@code DOCUMENTO}, {@code CONTRATO}, {@code
 * EVALUACION_MEDICA} o {@code ACTIVIDAD}); {@code hitoUnidad}, el de {@code
 * ck_aviso_unidad} ({@code DIAS_CALENDARIO} o {@code MESES}).</p>
 */
public interface RegistroDeAvisosDeVencimiento {

    /**
     * Borra todos los avisos ya emitidos sobre esta entidad, sea cual sea su
     * hito (CU-029 paso 6): al corregir la fecha, o al convertir el elemento
     * en permanente, los avisos emitidos sobre el valor anterior dejan de ser
     * válidos y el proceso periódico (CU-030) los recalcula contra el nuevo
     * valor en su siguiente ejecución.
     */
    void reiniciarPara(String entidadTipo, long entidadId);

    /**
     * CU-030 paso 4 · intenta registrar la emisión de un aviso para este hito
     * exacto. Devuelve {@code true} si el aviso era nuevo —había que
     * emitirlo— o {@code false} si ya existía.
     *
     * <p>Atómico frente a duplicados: se apoya en la restricción {@code
     * uq_aviso_emitido} como fuente de verdad en una sola sentencia, en vez
     * de comprobar primero y escribir después, que dejaría una ventana entre
     * las dos operaciones donde dos ejecuciones concurrentes del proceso
     * programado emitirían el mismo aviso dos veces.</p>
     */
    boolean intentarEmitir(String entidadTipo, long entidadId, short hitoCantidad, String hitoUnidad);
}
