package co.recuca.documental.dominio;

import co.recuca.compartido.dominio.FormatoDeArchivo;
import co.recuca.compartido.dominio.ReglaDeNegocioViolada;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/**
 * Un tipo de documento del catálogo administrable (CU-020, RF-DOC-01, RF-DOC-02,
 * RF-DOC-05, RF-DOC-07).
 *
 * <h2>Por qué este agregado va primero en todo M03</h2>
 *
 * <p>{@code documental.documento_empleado.tipo_documento_id} es {@code NOT
 * NULL}: sin al menos un tipo no puede cargarse ningún documento (CU-021). Es
 * la misma razón por la que {@code AdministrarCargos} va primero en M02
 * (DEC-074).</p>
 *
 * <h2>La unicidad del nombre no se valida aquí</h2>
 *
 * <p>La hace cumplir {@code uq_tipo_documento_nombre} sobre una columna {@code
 * citext} (CU-020 FE-01), por la misma razón que {@link
 * co.recuca.empleados.dominio.Cargo} no valida la suya: reimplementarlo en Java
 * daría dos verdades y una condición de carrera entre la comprobación y la
 * inserción.</p>
 *
 * <h2>Los cargos que exigen el tipo, como identificadores sueltos</h2>
 *
 * <p>{@code cargosQueExigen} guarda identificadores de {@code empleados.cargo},
 * no un objeto {@code Cargo}: este módulo no conoce el agregado de M02
 * (Arquitectura.md §3). Es una referencia de solo lectura hacia un catálogo
 * ajeno, exactamente como {@code tipo_documento_cargo.cargo_id} en la base —sin
 * clave foránea hacia una tabla que este contexto no posee, solo hacia la
 * columna que si posee (V4: «es la única dependencia inversa del modelo»).</p>
 *
 * <p><b>Un cargo desactivado en el catálogo de M02 no se retira de aquí</b>
 * (CU-020 FA-03): los empleados que aún lo tengan asignado deben conservar la
 * obligatoriedad. Retirarlo automáticamente sería una decisión de M03 sobre un
 * hecho de M02, y este agregado no la toma — simplemente conserva el
 * identificador que se le dio.</p>
 */
public final class TipoDocumento {

    private static final int MAXIMO_NOMBRE = 160;

    private final TipoDocumentoId id;                 // nulo mientras no se ha persistido
    private String nombre;
    private ObligatoriedadDeDocumento obligatoriedad;
    private Set<FormatoDeArchivo> formatosAdmitidos;
    private Set<Long> cargosQueExigen;
    private EstadoDeCatalogo estado;

    private TipoDocumento(TipoDocumentoId id, String nombre, ObligatoriedadDeDocumento obligatoriedad,
                          Set<FormatoDeArchivo> formatos, Set<Long> cargos, EstadoDeCatalogo estado) {
        this.id = id;
        this.nombre = nombre;
        this.obligatoriedad = obligatoriedad;
        this.formatosAdmitidos = formatos;
        this.cargosQueExigen = cargos;
        this.estado = estado;
    }

    /** CU-020 pasos 4 a 8 · tipo nuevo, todavía sin identificador. */
    public static TipoDocumento nuevo(String nombre, ObligatoriedadDeDocumento obligatoriedad,
                                      Collection<FormatoDeArchivo> formatosAdmitidos,
                                      Collection<Long> cargosQueExigen) {
        Objects.requireNonNull(obligatoriedad, "La obligatoriedad es obligatoria");
        return new TipoDocumento(null, exigirNombre(nombre), obligatoriedad,
                normalizarFormatos(formatosAdmitidos), normalizarCargos(obligatoriedad, cargosQueExigen),
                EstadoDeCatalogo.ACTIVO);
    }

    /**
     * Reconstrucción desde la base. <b>No revalida</b> la coherencia entre
     * obligatoriedad y cargos, por el mismo razonamiento que
     * {@code Cargo.rehidratar}: la carga inicial (V11) trae tipos
     * {@code CONDICIONADO_AL_CARGO} todavía sin ningún cargo asociado —quedan
     * así hasta que el administrador los configure por CU-020 FA-02—, y
     * revalidar al leer haría que el catálogo entero dejara de cargar por
     * culpa de una fila que la propia base admite sin protestar.
     */
    public static TipoDocumento rehidratar(TipoDocumentoId id, String nombre,
                                           ObligatoriedadDeDocumento obligatoriedad,
                                           Collection<FormatoDeArchivo> formatosAdmitidos,
                                           Collection<Long> cargosQueExigen,
                                           EstadoDeCatalogo estado) {
        return new TipoDocumento(Objects.requireNonNull(id, "Un tipo rehidratado tiene identificador"),
                nombre, obligatoriedad,
                Collections.unmodifiableSet(new LinkedHashSet<>(formatosAdmitidos)),
                Collections.unmodifiableSet(new LinkedHashSet<>(cargosQueExigen)),
                estado);
    }

    /**
     * CU-020 FA-02 · editar nombre, obligatoriedad, formatos y cargos exigidos.
     *
     * <p>Un solo método y no cuatro sueltos: los cuatro campos se diligencian en
     * el mismo formulario (paso 4) y su coherencia —cargos no vacíos si y solo si
     * la obligatoriedad es condicionada— solo se puede comprobar teniéndolos
     * todos a la vez.</p>
     */
    public void editar(String nombreNuevo, ObligatoriedadDeDocumento obligatoriedadNueva,
                       Collection<FormatoDeArchivo> formatosNuevos, Collection<Long> cargosNuevos) {
        Objects.requireNonNull(obligatoriedadNueva, "La obligatoriedad es obligatoria");
        this.nombre = exigirNombre(nombreNuevo);
        this.obligatoriedad = obligatoriedadNueva;
        this.formatosAdmitidos = normalizarFormatos(formatosNuevos);
        this.cargosQueExigen = normalizarCargos(obligatoriedadNueva, cargosNuevos);
    }

    /** CU-020 FA-01 · desactivar. Los documentos ya cargados bajo el tipo permanecen (RN-19). */
    public void desactivar() {
        this.estado = EstadoDeCatalogo.DESACTIVADO;
    }

    public void reactivar() {
        this.estado = EstadoDeCatalogo.ACTIVO;
    }

    /** Si el formato pertenece a los admitidos por este tipo (CU-021 FE-01). */
    public boolean admite(FormatoDeArchivo formato) {
        return formatosAdmitidos.contains(formato);
    }

    /** Si este tipo, condicionado o no, exige el documento al cargo dado (RN-10). */
    public boolean exigidoParaElCargo(long cargoId) {
        return switch (obligatoriedad) {
            case OBLIGATORIO -> true;
            case OPCIONAL -> false;
            case CONDICIONADO_AL_CARGO -> cargosQueExigen.contains(cargoId);
        };
    }

    private static String exigirNombre(String valor) {
        return Textos.obligatorio(valor, "nombre del tipo de documento", MAXIMO_NOMBRE);
    }

    private static Set<FormatoDeArchivo> normalizarFormatos(Collection<FormatoDeArchivo> formatos) {
        Objects.requireNonNull(formatos, "Los formatos admitidos son obligatorios");
        Set<FormatoDeArchivo> unicos = new LinkedHashSet<>(formatos);
        if (unicos.isEmpty()) {
            // CU-020 paso 7 / criterio de aceptación: al menos un formato admitido.
            throw new ReglaDeNegocioViolada("TIPO_DOCUMENTO_SIN_FORMATOS",
                    "Un tipo de documento debe admitir al menos un formato de archivo (CU-020 paso 7).");
        }
        return Collections.unmodifiableSet(unicos);
    }

    private static Set<Long> normalizarCargos(ObligatoriedadDeDocumento obligatoriedad, Collection<Long> cargos) {
        Objects.requireNonNull(cargos, "La lista de cargos no puede ser nula (vacía si no aplica)");
        Set<Long> unicos = Collections.unmodifiableSet(new LinkedHashSet<>(cargos));
        if (obligatoriedad.exigeCargos() && unicos.isEmpty()) {
            // CU-020 paso 5: condicionado al cargo exige seleccionar al menos uno.
            throw new ReglaDeNegocioViolada("TIPO_DOCUMENTO_CONDICIONADO_SIN_CARGOS",
                    "Un tipo condicionado al cargo debe indicar al menos un cargo que lo exija (CU-020 paso 5, RN-10).");
        }
        if (!obligatoriedad.exigeCargos() && !unicos.isEmpty()) {
            throw new ReglaDeNegocioViolada("TIPO_DOCUMENTO_CARGOS_SIN_CONDICION",
                    "Solo un tipo condicionado al cargo puede tener cargos asociados (RN-10).");
        }
        return unicos;
    }

    public Optional<TipoDocumentoId> id()              { return Optional.ofNullable(id); }
    public String nombre()                             { return nombre; }
    public ObligatoriedadDeDocumento obligatoriedad()   { return obligatoriedad; }
    public Set<FormatoDeArchivo> formatosAdmitidos()    { return formatosAdmitidos; }
    public Set<Long> cargosQueExigen()                  { return cargosQueExigen; }
    public EstadoDeCatalogo estado()                    { return estado; }
    public boolean esSeleccionable()                    { return estado.esSeleccionable(); }

    @Override
    public String toString() {
        return "TipoDocumento[" + (id == null ? "nuevo" : id) + " " + nombre
                + " " + obligatoriedad + " " + estado + "]";
    }
}
