package co.recuca.biblioteca.aplicacion.puerto;

import co.recuca.biblioteca.dominio.BibliotecaId;
import co.recuca.biblioteca.dominio.CarpetaBiblioteca;
import co.recuca.biblioteca.dominio.CarpetaId;

import java.util.List;
import java.util.Optional;

/**
 * CU-108 · persistencia de la estructura de carpetas.
 *
 * <p>La ruta materializada ({@code carpeta_biblioteca.ruta}) es un detalle de
 * este puerto, no algo que la aplicación manipule como texto: {@link #crear}
 * la calcula a partir del identificador recién asignado, {@link #mover} la
 * recalcula para la carpeta movida y para toda su descendencia, y
 * {@link #esAncestroOIgual} resuelve la pregunta de ciclos (INV-CAR-B-02) sin
 * que el caso de uso necesite conocer el formato {@code /1/5/9/}.</p>
 */
public interface CarpetaRepositorio {

    /** CU-107 paso 7, CU-108 paso 3 · inserta y calcula su ruta materializada. */
    CarpetaBiblioteca crear(CarpetaBiblioteca nueva);

    /** CU-108 paso 3, FA-02 · renombrar o retirar de la vista. No cambia la ruta ni el padre. */
    CarpetaBiblioteca guardar(CarpetaBiblioteca carpeta);

    Optional<CarpetaBiblioteca> porId(CarpetaId id);

    Optional<CarpetaBiblioteca> raizDe(BibliotecaId bibliotecaId);

    /** CU-108 paso 2 · subcarpetas directas. {@code incluirRetiradas} para CU-110 FA-01. */
    List<CarpetaBiblioteca> hijasDe(CarpetaId carpetaPadreId, boolean incluirRetiradas);

    /** CU-108 FA-01 · todas las carpetas visibles de la biblioteca, para elegir un destino al mover. */
    List<CarpetaBiblioteca> listarVisiblesDe(BibliotecaId bibliotecaId);

    /**
     * INV-CAR-B-02 · si {@code posibleAncestro} es la propia carpeta o un
     * ancestro suyo. Mover una carpeta dentro de sí misma o de una
     * descendiente produciría una estructura cíclica (CU-108 FE-02).
     */
    boolean esAncestroOIgual(CarpetaId posibleAncestro, CarpetaId carpeta);

    /**
     * CU-108 FA-01 · mueve la carpeta a un nuevo padre y recalcula la ruta
     * materializada de ella y de toda su descendencia, conservando sus
     * versiones y su auditoría intactas.
     */
    void mover(CarpetaId id, CarpetaId nuevoPadreId);

    /** CU-108 FA-02 · cuántos archivos visibles hay en esta carpeta y su descendencia, para la advertencia previa. */
    long contarArchivosVisiblesDebajo(CarpetaId carpetaId);
}
