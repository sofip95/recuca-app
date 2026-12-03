package co.recuca.compartido.dominio;

/**
 * Puerto de almacenamiento de objetos (DEC-042, DEC-155).
 *
 * <h2>Por qué es un puerto y no una llamada directa a un SDK</h2>
 *
 * <p>En producción, el destino es el bucket S3 nativo de Railway (DEC-042). En
 * desarrollo, DEC-155 decidió un adaptador de filesystem local en vez de
 * levantar MinIO: el contrato que prueba ese adaptador es el mismo que tendrá
 * que cumplir el de S3, así que cambiar de uno a otro es sustituir el
 * adaptador, no tocar ningún caso de uso.</p>
 *
 * <h2>Solo dos operaciones, y no hay borrar ni listar</h2>
 *
 * <p>RN-19: ningún caso de uso del sistema borra físicamente un archivo. Un
 * método {@code eliminar} aquí sería una vía que ningún flujo necesita y que
 * alguien podría llamar por error. Tampoco hay {@code listar}: cada contexto
 * ya sabe qué rutas guardó, en sus propias tablas.</p>
 */
public interface AlmacenDeArchivos {

    /**
     * Guarda el contenido y devuelve la referencia completa, con la ruta que
     * el adaptador decidió, el tamaño y la huella SHA-256 calculados a partir
     * de los bytes reales.
     *
     * @param carpeta espacio de nombres del contexto que llama (p. ej.
     *                {@code "documental"}), para que dos contextos que
     *                guarden un archivo con el mismo nombre no se pisen.
     */
    ArchivoAlmacenado guardar(String carpeta, String nombreOriginal, String formato, byte[] contenido);

    /** Lee el contenido de una referencia ya guardada, para descargarlo o servirlo. */
    byte[] leer(String ruta);
}
