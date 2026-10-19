package co.recuca.biblioteca.dominio;

import co.recuca.compartido.dominio.ArchivoAlmacenado;
import co.recuca.compartido.dominio.CuentaAccesoId;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

/**
 * Una versión de un archivo de biblioteca (RF-BIB-03, CU-109, CU-110).
 *
 * <h2>Restaurar inserta, nunca revierte</h2>
 *
 * <p>CU-110 FA-02: restaurar una versión antigua como vigente crea una versión
 * nueva con el mismo archivo almacenado que la restaurada; no reactiva la fila
 * anterior ni retrocede el consecutivo (INV-VAR-02, mismo mecanismo que
 * {@code VersionDocumento} en M03). La secuencia de números queda completa y
 * sin saltos, y el historial refleja que hubo una restauración en vez de
 * aparentar que nunca pasó nada.</p>
 *
 * <h2>Por qué no es parte del agregado {@code ArchivoBiblioteca}</h2>
 *
 * <p>Tiene su propia identidad, su propia fecha y su propio autor —{@code
 * fecha_carga} y {@code cargado_por} son una excepción declarada al criterio
 * C8, igual que en {@code VersionDocumento}: CU-110 los MUESTRA al consultar
 * versiones—. Vive como entidad hija, gestionada por el mismo puerto que
 * gestiona el archivo.</p>
 */
public final class VersionArchivo {

    private final VersionArchivoId id;          // nulo mientras no se ha persistido
    private final ArchivoId archivoId;
    private final int numero;
    private final ArchivoAlmacenado archivo;
    private final Instant fechaCarga;
    private final CuentaAccesoId cargadoPor;
    private final boolean vigente;

    private VersionArchivo(VersionArchivoId id, ArchivoId archivoId, int numero, ArchivoAlmacenado archivo,
                           Instant fechaCarga, CuentaAccesoId cargadoPor, boolean vigente) {
        this.id = id;
        this.archivoId = Objects.requireNonNull(archivoId, "La versión pertenece a un archivo");
        if (numero < 1) {
            throw new IllegalArgumentException("El número de versión empieza en 1");
        }
        this.numero = numero;
        this.archivo = Objects.requireNonNull(archivo, "La versión necesita un archivo");
        this.fechaCarga = Objects.requireNonNull(fechaCarga, "Falta el instante de la carga");
        this.cargadoPor = cargadoPor;
        this.vigente = vigente;
    }

    /** CU-109 paso 4 · primera versión de un archivo recién creado. */
    public static VersionArchivo primera(ArchivoId archivoId, ArchivoAlmacenado archivo, Instant ahora,
                                         CuentaAccesoId cargadoPor) {
        return new VersionArchivo(null, archivoId, 1, archivo, ahora, cargadoPor, true);
    }

    /** CU-109 FA-01, CU-110 FA-02 · versión siguiente de un archivo que ya tenía al menos una. */
    public static VersionArchivo siguiente(ArchivoId archivoId, int numeroAnterior, ArchivoAlmacenado archivo,
                                           Instant ahora, CuentaAccesoId cargadoPor) {
        return new VersionArchivo(null, archivoId, numeroAnterior + 1, archivo, ahora, cargadoPor, true);
    }

    /** Reconstrucción desde la base. No revalida. */
    public static VersionArchivo rehidratar(VersionArchivoId id, ArchivoId archivoId, int numero,
                                            ArchivoAlmacenado archivo, Instant fechaCarga, CuentaAccesoId cargadoPor,
                                            boolean vigente) {
        return new VersionArchivo(Objects.requireNonNull(id, "Una versión rehidratada tiene identificador"),
                archivoId, numero, archivo, fechaCarga, cargadoPor, vigente);
    }

    public Optional<VersionArchivoId> id()        { return Optional.ofNullable(id); }
    public ArchivoId archivoId()                  { return archivoId; }
    public int numero()                           { return numero; }
    public ArchivoAlmacenado archivo()            { return archivo; }
    public Instant fechaCarga()                   { return fechaCarga; }
    public Optional<CuentaAccesoId> cargadoPor()  { return Optional.ofNullable(cargadoPor); }
    public boolean vigente()                      { return vigente; }

    @Override
    public String toString() {
        return "VersionArchivo[" + (id == null ? "nueva" : id) + " archivo=" + archivoId
                + " n=" + numero + " vigente=" + vigente + "]";
    }
}
