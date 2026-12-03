package co.recuca.biblioteca.dominio;

/**
 * Estado de visibilidad de una carpeta o de un archivo de biblioteca
 * (CU-108 FA-02, CU-110 FA-01).
 *
 * <p>RN-19: retirar de la vista conserva el contenido —carpeta, subcarpetas,
 * archivos y versiones— de forma indefinida; no existe un estado que lo
 * elimine. Compartido entre {@link CarpetaBiblioteca} y
 * {@link ArchivoBiblioteca} porque las dos tablas usan el mismo par de
 * valores con el mismo significado (V7).</p>
 */
public enum EstadoDeVisibilidad {
    VISIBLE,
    RETIRADO_DE_VISTA
}
