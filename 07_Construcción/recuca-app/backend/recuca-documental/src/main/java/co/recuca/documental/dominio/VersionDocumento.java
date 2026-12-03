package co.recuca.documental.dominio;

import co.recuca.compartido.dominio.ArchivoAlmacenado;
import co.recuca.compartido.dominio.CuentaAccesoId;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

/**
 * Una versión de un documento del empleado (RF-DOC-06, CU-021, CU-023, CU-028).
 *
 * <h2>Reemplazar nunca sobrescribe</h2>
 *
 * <p>Cargar un documento del mismo tipo no muta la versión anterior: crea una
 * versión nueva y dos consultas ({@code uq_version_documento_vigente}) se
 * encargan de que exista exactamente una vigente a la vez (INV-DOC-02). Este
 * objeto no decide cuál es la anterior ni la marca —eso lo hace el
 * repositorio, en la misma operación que inserta esta—, porque «marcar la
 * anterior como no vigente» no es un dato de esta versión sino un efecto
 * sobre otra fila.</p>
 *
 * <h2>Por qué no es parte del agregado {@code DocumentoEmpleado}</h2>
 *
 * <p>Tiene su propia identidad, su propia fecha y su propio autor —al punto de
 * que {@code fecha_carga} y {@code cargado_por} son una excepción declarada al
 * criterio C8 (V4: «CU-028 lo MUESTRA al consultar versiones, de modo que es
 * dato de negocio y no de traza»)—. Modelarla como valor incrustado en
 * {@code DocumentoEmpleado} perdería esa identidad; modelarla como aggregate
 * root propio le daría un ciclo de vida que no tiene —nunca se crea sin un
 * documento—. Vive como entidad hija, gestionada por el mismo puerto que
 * gestiona el documento.</p>
 */
public final class VersionDocumento {

    private final VersionDocumentoId id;              // nulo mientras no se ha persistido
    private final DocumentoId documentoEmpleadoId;
    private final int numero;
    private final ArchivoAlmacenado archivo;
    private final Instant fechaCarga;
    private final CuentaAccesoId cargadoPor;
    private final OrigenDeLaVersion origen;
    private final Long solicitudHabilitacionId;        // solo si origen es EMPLEADO_BAJO_SOLICITUD
    private final boolean vigente;

    private VersionDocumento(VersionDocumentoId id, DocumentoId documentoEmpleadoId, int numero,
                             ArchivoAlmacenado archivo, Instant fechaCarga, CuentaAccesoId cargadoPor,
                             OrigenDeLaVersion origen, Long solicitudHabilitacionId, boolean vigente) {
        this.id = id;
        this.documentoEmpleadoId = Objects.requireNonNull(documentoEmpleadoId, "La versión pertenece a un documento");
        if (numero < 1) {
            throw new IllegalArgumentException("El número de versión empieza en 1");
        }
        this.numero = numero;
        this.archivo = Objects.requireNonNull(archivo, "La versión necesita un archivo");
        this.fechaCarga = Objects.requireNonNull(fechaCarga, "Falta el instante de la carga");
        this.cargadoPor = cargadoPor;
        this.origen = Objects.requireNonNull(origen, "El origen es obligatorio");
        if (origen == OrigenDeLaVersion.EMPLEADO_BAJO_SOLICITUD && solicitudHabilitacionId == null) {
            throw new IllegalArgumentException(
                    "Una versión cargada por el empleado debe indicar la solicitud que la habilitó (CU-023)");
        }
        if (origen != OrigenDeLaVersion.EMPLEADO_BAJO_SOLICITUD && solicitudHabilitacionId != null) {
            throw new IllegalArgumentException("Solo las versiones cargadas por el empleado llevan solicitud");
        }
        this.solicitudHabilitacionId = solicitudHabilitacionId;
        this.vigente = vigente;
    }

    /** CU-021 · primera versión de un documento recién creado. */
    public static VersionDocumento primera(DocumentoId documentoEmpleadoId, ArchivoAlmacenado archivo,
                                           Instant ahora, CuentaAccesoId cargadoPor, OrigenDeLaVersion origen,
                                           Long solicitudHabilitacionId) {
        return new VersionDocumento(null, documentoEmpleadoId, 1, archivo, ahora, cargadoPor, origen,
                solicitudHabilitacionId, true);
    }

    /** CU-021 FA-01, CU-023 · versión siguiente de un documento que ya tenía al menos una. */
    public static VersionDocumento siguiente(DocumentoId documentoEmpleadoId, int numeroAnterior,
                                             ArchivoAlmacenado archivo, Instant ahora, CuentaAccesoId cargadoPor,
                                             OrigenDeLaVersion origen, Long solicitudHabilitacionId) {
        return new VersionDocumento(null, documentoEmpleadoId, numeroAnterior + 1, archivo, ahora, cargadoPor,
                origen, solicitudHabilitacionId, true);
    }

    /** Reconstrucción desde la base. No revalida (mismo razonamiento que {@code TipoDocumento.rehidratar}). */
    public static VersionDocumento rehidratar(VersionDocumentoId id, DocumentoId documentoEmpleadoId, int numero,
                                              ArchivoAlmacenado archivo, Instant fechaCarga, CuentaAccesoId cargadoPor,
                                              OrigenDeLaVersion origen, Long solicitudHabilitacionId, boolean vigente) {
        return new VersionDocumento(Objects.requireNonNull(id, "Una versión rehidratada tiene identificador"),
                documentoEmpleadoId, numero, archivo, fechaCarga, cargadoPor, origen, solicitudHabilitacionId, vigente);
    }

    public Optional<VersionDocumentoId> id() { return Optional.ofNullable(id); }
    public DocumentoId documentoEmpleadoId() { return documentoEmpleadoId; }
    public int numero()                      { return numero; }
    public ArchivoAlmacenado archivo()       { return archivo; }
    public Instant fechaCarga()              { return fechaCarga; }
    public Optional<CuentaAccesoId> cargadoPor() { return Optional.ofNullable(cargadoPor); }
    public OrigenDeLaVersion origen()        { return origen; }
    public Optional<Long> solicitudHabilitacionId() { return Optional.ofNullable(solicitudHabilitacionId); }
    public boolean vigente()                 { return vigente; }

    @Override
    public String toString() {
        return "VersionDocumento[" + (id == null ? "nueva" : id) + " doc=" + documentoEmpleadoId
                + " n=" + numero + " vigente=" + vigente + "]";
    }
}
