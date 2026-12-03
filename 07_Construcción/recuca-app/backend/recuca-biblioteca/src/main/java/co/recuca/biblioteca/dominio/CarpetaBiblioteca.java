package co.recuca.biblioteca.dominio;

import java.util.Objects;
import java.util.Optional;

/**
 * Una carpeta dentro de la estructura jerárquica de una biblioteca (RF-BIB-02,
 * CU-108).
 *
 * <h2>La ruta materializada no vive aquí</h2>
 *
 * <p>{@code carpeta_biblioteca.ruta} (formato {@code /1/5/9/}, V7) es un dato
 * derivado que la aplicación mantiene al crear y al mover, no un invariante
 * que este objeto pueda calcular: depende de su propio identificador
 * autogenerado, que no existe todavía cuando se construye una carpeta nueva.
 * Por eso este agregado no tiene una propiedad {@code ruta} — la detección de
 * ciclos (INV-CAR-B-02) y el cálculo de la ruta nueva al mover viven en el
 * caso de uso, que sí conoce las rutas ya persistidas de toda la cadena de
 * ancestros.</p>
 */
public final class CarpetaBiblioteca {

    private static final int MAXIMO_NOMBRE = 160;

    private final CarpetaId id;                 // nulo mientras no se ha persistido
    private final BibliotecaId bibliotecaId;
    private final CarpetaId carpetaPadreId;      // nulo en la raíz
    private String nombre;
    private EstadoDeVisibilidad estado;

    private CarpetaBiblioteca(CarpetaId id, BibliotecaId bibliotecaId, CarpetaId carpetaPadreId, String nombre,
                              EstadoDeVisibilidad estado) {
        this.id = id;
        this.bibliotecaId = Objects.requireNonNull(bibliotecaId, "La carpeta pertenece a una biblioteca");
        this.carpetaPadreId = carpetaPadreId;
        this.nombre = exigirNombre(nombre);
        this.estado = Objects.requireNonNull(estado, "El estado es obligatorio");
    }

    /** CU-107 paso 7 · la carpeta raíz, creada junto con la biblioteca. */
    public static CarpetaBiblioteca raiz(BibliotecaId bibliotecaId, String nombre) {
        return new CarpetaBiblioteca(null, bibliotecaId, null, nombre, EstadoDeVisibilidad.VISIBLE);
    }

    /** CU-108 paso 3 · una subcarpeta nueva dentro de una carpeta contenedora. */
    public static CarpetaBiblioteca nueva(BibliotecaId bibliotecaId, CarpetaId carpetaPadreId, String nombre) {
        return new CarpetaBiblioteca(null, bibliotecaId,
                Objects.requireNonNull(carpetaPadreId, "Una subcarpeta necesita una carpeta contenedora"),
                nombre, EstadoDeVisibilidad.VISIBLE);
    }

    /** Reconstrucción desde la base. No revalida. */
    public static CarpetaBiblioteca rehidratar(CarpetaId id, BibliotecaId bibliotecaId, CarpetaId carpetaPadreId,
                                               String nombre, EstadoDeVisibilidad estado) {
        return new CarpetaBiblioteca(Objects.requireNonNull(id, "Una carpeta rehidratada tiene identificador"),
                bibliotecaId, carpetaPadreId, nombre, estado);
    }

    /** CU-108 paso 3 · renombrar. El cambio afecta solo al rótulo. */
    public void renombrar(String nombreNuevo) {
        this.nombre = exigirNombre(nombreNuevo);
    }

    /**
     * CU-108 FA-02 · retirar de la vista. La carpeta y su contenido se
     * conservan (RN-19); quien llama es responsable de advertir cuántos
     * archivos quedarán fuera de la vista antes de confirmar.
     */
    public void retirarDeVista() {
        this.estado = EstadoDeVisibilidad.RETIRADO_DE_VISTA;
    }

    /**
     * CU-108 FA-03 · restaurar a la vista una carpeta antes retirada. El
     * contenido nunca se perdió (RN-19); esto solo revierte el estado.
     */
    public void restaurar() {
        this.estado = EstadoDeVisibilidad.VISIBLE;
    }

    public boolean esRaiz() {
        return carpetaPadreId == null;
    }

    private static String exigirNombre(String valor) {
        return Textos.obligatorio(valor, "nombre de la carpeta", MAXIMO_NOMBRE);
    }

    public Optional<CarpetaId> id()              { return Optional.ofNullable(id); }
    public BibliotecaId bibliotecaId()           { return bibliotecaId; }
    public Optional<CarpetaId> carpetaPadreId()  { return Optional.ofNullable(carpetaPadreId); }
    public String nombre()                       { return nombre; }
    public EstadoDeVisibilidad estado()          { return estado; }

    @Override
    public String toString() {
        return "CarpetaBiblioteca[" + (id == null ? "nueva" : id) + " " + nombre + " " + estado + "]";
    }
}
