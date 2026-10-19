package co.recuca.biblioteca.dominio;

import java.util.Objects;
import java.util.Optional;

/**
 * Un espacio documental de solo almacenamiento (RF-BIB-01, CU-107).
 *
 * <h2>Por qué este módulo existe</h2>
 *
 * <p>Es el mecanismo de escalabilidad del sistema (M11.md, notas
 * transversales): habilita espacios documentales para procesos que hoy no
 * existen, sin desarrollo adicional. Sin él, cada proceso documental nuevo
 * —un plan, un programa, un requerimiento normativo que aparezca— exigiría
 * código. Con él, el administrador lo habilita el mismo día (CU-107).</p>
 *
 * <h2>La carpeta raíz nace con la biblioteca, pero después</h2>
 *
 * <p>{@code carpetaRaizId} es nulo mientras el agregado no se ha persistido:
 * la carpeta raíz necesita el identificador de la biblioteca para existir
 * (es su primera fila de {@code carpeta_biblioteca}), así que el orden real
 * es insertar la biblioteca, crear su carpeta raíz, y solo entonces fijar
 * {@code carpeta_raiz_id} — lo hace el caso de uso, no este objeto, porque
 * es una secuencia entre dos agregados, no un invariante de uno solo.</p>
 */
public final class BibliotecaDocumental {

    private static final int MAXIMO_NOMBRE = 160;
    private static final int MAXIMO_DESCRIPCION = 500;

    private final BibliotecaId id;                 // nulo mientras no se ha persistido
    private String nombre;
    private String descripcion;
    private EstadoDeBiblioteca estado;
    private final CarpetaId carpetaRaizId;          // nulo hasta que el caso de uso la crea y la fija

    private BibliotecaDocumental(BibliotecaId id, String nombre, String descripcion, EstadoDeBiblioteca estado,
                                 CarpetaId carpetaRaizId) {
        this.id = id;
        this.nombre = nombre;
        this.descripcion = descripcion;
        this.estado = Objects.requireNonNull(estado, "El estado es obligatorio");
        this.carpetaRaizId = carpetaRaizId;
    }

    /** CU-107 pasos 4 a 6 · biblioteca nueva, todavía sin carpeta raíz. */
    public static BibliotecaDocumental nueva(String nombre, String descripcion) {
        return new BibliotecaDocumental(null, exigirNombre(nombre), opcionalDescripcion(descripcion),
                EstadoDeBiblioteca.ACTIVO, null);
    }

    /** Reconstrucción desde la base. No revalida, mismo razonamiento que {@code TipoDocumento.rehidratar}. */
    public static BibliotecaDocumental rehidratar(BibliotecaId id, String nombre, String descripcion,
                                                  EstadoDeBiblioteca estado, CarpetaId carpetaRaizId) {
        return new BibliotecaDocumental(Objects.requireNonNull(id, "Una biblioteca rehidratada tiene identificador"),
                nombre, descripcion, estado, carpetaRaizId);
    }

    /** CU-107 FA-01 · renombrar. La estructura y los archivos permanecen intactos. */
    public void renombrar(String nombreNuevo) {
        this.nombre = exigirNombre(nombreNuevo);
    }

    public void editarDescripcion(String descripcionNueva) {
        this.descripcion = opcionalDescripcion(descripcionNueva);
    }

    /** CU-107 FA-02 · desactivar. Sale del menú activo; su contenido se conserva (RN-19). */
    public void desactivar() {
        this.estado = EstadoDeBiblioteca.DESACTIVADO;
    }

    public void reactivar() {
        this.estado = EstadoDeBiblioteca.ACTIVO;
    }

    private static String exigirNombre(String valor) {
        return Textos.obligatorio(valor, "nombre de la biblioteca", MAXIMO_NOMBRE);
    }

    private static String opcionalDescripcion(String valor) {
        return Textos.opcional(valor, "descripción de la biblioteca", MAXIMO_DESCRIPCION);
    }

    public Optional<BibliotecaId> id()        { return Optional.ofNullable(id); }
    public String nombre()                    { return nombre; }
    public Optional<String> descripcion()     { return Optional.ofNullable(descripcion); }
    public EstadoDeBiblioteca estado()        { return estado; }
    public boolean esSeleccionable()          { return estado.esSeleccionable(); }
    public Optional<CarpetaId> carpetaRaizId() { return Optional.ofNullable(carpetaRaizId); }

    @Override
    public String toString() {
        return "BibliotecaDocumental[" + (id == null ? "nueva" : id) + " " + nombre + " " + estado + "]";
    }
}
