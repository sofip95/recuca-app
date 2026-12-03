package co.recuca.biblioteca.dominio;

import java.util.Objects;
import java.util.Optional;

/**
 * Un archivo lógico dentro de una carpeta de biblioteca (RF-BIB-02, CU-109).
 *
 * <p>Es el contenedor de versiones: subir un archivo con un nombre que ya
 * existe en la misma carpeta crea una versión nueva de este mismo archivo
 * lógico, nunca sobrescribe (RF-BIB-03, CU-109 FA-01). La unicidad del nombre
 * dentro de la carpeta la hace cumplir {@code uq_archivo_biblioteca_nombre}
 * (DEC-050): este objeto no la valida, por la misma razón que
 * {@code TipoDocumento} no valida la suya.</p>
 */
public final class ArchivoBiblioteca {

    private static final int MAXIMO_NOMBRE = 160;

    private final ArchivoId id;                 // nulo mientras no se ha persistido
    private final CarpetaId carpetaId;
    private final String nombre;
    private EstadoDeVisibilidad estado;

    private ArchivoBiblioteca(ArchivoId id, CarpetaId carpetaId, String nombre, EstadoDeVisibilidad estado) {
        this.id = id;
        this.carpetaId = Objects.requireNonNull(carpetaId, "El archivo pertenece a una carpeta");
        this.nombre = Textos.obligatorio(nombre, "nombre del archivo", MAXIMO_NOMBRE);
        this.estado = Objects.requireNonNull(estado, "El estado es obligatorio");
    }

    /** CU-109 paso 4 · archivo lógico nuevo, con su primera versión por crear. */
    public static ArchivoBiblioteca nuevo(CarpetaId carpetaId, String nombre) {
        return new ArchivoBiblioteca(null, carpetaId, nombre, EstadoDeVisibilidad.VISIBLE);
    }

    /** Reconstrucción desde la base. No revalida. */
    public static ArchivoBiblioteca rehidratar(ArchivoId id, CarpetaId carpetaId, String nombre,
                                               EstadoDeVisibilidad estado) {
        return new ArchivoBiblioteca(Objects.requireNonNull(id, "Un archivo rehidratado tiene identificador"),
                carpetaId, nombre, estado);
    }

    public Optional<ArchivoId> id()      { return Optional.ofNullable(id); }
    public CarpetaId carpetaId()         { return carpetaId; }
    public String nombre()               { return nombre; }
    public EstadoDeVisibilidad estado()  { return estado; }

    @Override
    public String toString() {
        return "ArchivoBiblioteca[" + (id == null ? "nuevo" : id) + " " + nombre + " " + estado + "]";
    }
}
