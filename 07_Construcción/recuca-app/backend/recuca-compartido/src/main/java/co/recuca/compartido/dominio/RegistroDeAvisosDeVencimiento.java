package co.recuca.compartido.dominio;

/**
 * Registro de qué avisos de anticipación ya se emitieron sobre un elemento
 * sujeto a vencimiento ({@code compartido.aviso_vencimiento_emitido},
 * RF-NOT-07, DEC-028, DEC-045).
 *
 * <p>Vive en {@code recuca-compartido}, igual que {@link AlmacenDeArchivos}:
 * la tabla sirve a cuatro contextos —documentos, contratos, licencias de
 * conducción y exámenes médicos— y replicar este puerto por contexto
 * duplicaría cuatro veces el mismo motor de vencimientos.</p>
 *
 * <p>Un solo método porque es todo lo que CU-029 paso 6 necesita: al corregir
 * la fecha (o al convertir el documento en permanente, FA-01), los avisos ya
 * emitidos sobre el valor anterior dejan de ser válidos y se borran para que
 * el proceso periódico (CU-030, pendiente de construir) los recalcule contra
 * el nuevo valor. No hay método de lectura porque ningún caso de uso
 * construido hasta ahora necesita consultarlos, solo reiniciarlos.</p>
 */
public interface RegistroDeAvisosDeVencimiento {

    /**
     * Borra todos los avisos ya emitidos sobre esta entidad, sea cual sea su
     * hito. {@code entidadTipo} es el literal exacto de
     * {@code ck_aviso_entidad} ({@code DOCUMENTO}, {@code CONTRATO},
     * {@code EVALUACION_MEDICA} o {@code ACTIVIDAD}).
     */
    void reiniciarPara(String entidadTipo, long entidadId);
}
