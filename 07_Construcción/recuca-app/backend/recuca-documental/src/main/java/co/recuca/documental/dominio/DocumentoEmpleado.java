package co.recuca.documental.dominio;

import co.recuca.compartido.dominio.EmpleadoId;
import co.recuca.compartido.dominio.EstadoDeFirma;
import co.recuca.compartido.dominio.PeriodoLaboralId;
import co.recuca.compartido.dominio.ReglaDeNegocioViolada;

import java.time.LocalDate;
import java.util.Objects;
import java.util.Optional;

/**
 * Un documento del empleado, sin su archivo (RF-DOC-01, CU-021).
 *
 * <p>El archivo no está aquí: cada carga produce una {@link VersionDocumento}
 * (criterio C5, RF-DOC-06). Este agregado es el punto de clasificación —tipo,
 * nombre, vencimiento— y el punto donde vive RN-19: retirar de la vista es un
 * cambio de estado, nunca un borrado.</p>
 *
 * <h2>«Otro»: sin tipo del catálogo (CU-021 FA-04)</h2>
 *
 * <p>{@link #tipoDocumentoId()} es opcional: nulo cuando el documento se
 * carga como «Otro», con solo un nombre libre y sin ninguno de los tipos de
 * {@code documental.tipo_documento}. No participa en {@code
 * uq_documento_tipo_vigente} ni en las reglas de obligatoriedad o formato por
 * tipo —no hay tipo con el cual aplicarlas— así que cada carga «Otro» nace
 * como un documento nuevo, nunca como una versión de uno existente.</p>
 *
 * <h2>«Vencido» no se almacena (DEC-031)</h2>
 *
 * <p>{@link #estaVencido(LocalDate)} compara la fecha de vencimiento con una
 * fecha que recibe como parámetro, nunca con el reloj del sistema
 * directamente: el dominio no llama a {@code LocalDate.now()} (regla de
 * arquitectura), y comparar en cada consulta es lo que le permite a RF-DOC-03
 * cumplirse sin una tarea que marque documentos como vencidos.</p>
 *
 * <h2>Estado de la firma digital (DEC-200)</h2>
 *
 * <p>Un documento del catálogo puede enviarse a firma (M15). {@link
 * #estadoFirma()} es el reflejo de en qué va esa firma —nulo si nunca se
 * envió— y lo mantienen los suscriptores de los eventos de firma, no el
 * administrador. Un rechazo NO retira el documento de la vista: queda vigente,
 * marcado con el rechazo y su motivo, y decidir qué hacer con él (reemplazarlo,
 * retirarlo) sigue siendo del administrador.</p>
 */
public final class DocumentoEmpleado {

    private static final int MAXIMO_NOMBRE = 255;
    private static final int MAXIMO_MOTIVO = 500;
    private static final int MAXIMO_MOTIVO_FIRMA = 1000;

    private final DocumentoId id;                     // nulo mientras no se ha persistido
    private final EmpleadoId empleadoId;
    private final PeriodoLaboralId periodoLaboralId;
    private final TipoDocumentoId tipoDocumentoId;
    private String nombre;
    private boolean tieneVencimiento;
    private LocalDate fechaVencimiento;
    private EstadoDelDocumento estado;
    private String motivoRetiro;
    private EstadoDeFirma estadoFirma;                // nulo si nunca se envió a firma (DEC-200)
    private String motivoRechazoFirma;                // solo cuando estadoFirma es RECHAZADO

    private DocumentoEmpleado(DocumentoId id, EmpleadoId empleadoId, PeriodoLaboralId periodoLaboralId,
                              TipoDocumentoId tipoDocumentoId, String nombre, boolean tieneVencimiento,
                              LocalDate fechaVencimiento, EstadoDelDocumento estado, String motivoRetiro,
                              EstadoDeFirma estadoFirma, String motivoRechazoFirma) {
        this.id = id;
        this.empleadoId = Objects.requireNonNull(empleadoId, "El documento necesita un empleado");
        this.periodoLaboralId = Objects.requireNonNull(periodoLaboralId,
                "El documento pertenece a un periodo laboral (criterio C7)");
        // Nulo cuando el documento es «Otro»: una carga con nombre libre, sin
        // tipo del catálogo (hallazgo de producto, CU-021 FA-04).
        this.tipoDocumentoId = tipoDocumentoId;
        this.nombre = exigirNombre(nombre);
        exigirCoherenciaDeVencimiento(tieneVencimiento, fechaVencimiento);
        this.tieneVencimiento = tieneVencimiento;
        this.fechaVencimiento = fechaVencimiento;
        this.estado = Objects.requireNonNull(estado, "El estado es obligatorio");
        this.motivoRetiro = motivoRetiro;
        this.estadoFirma = estadoFirma;
        this.motivoRechazoFirma = motivoRechazoFirma;
    }

    /** CU-021 pasos 2 a 6 · documento nuevo, todavía sin identificador. */
    public static DocumentoEmpleado nuevo(EmpleadoId empleadoId, PeriodoLaboralId periodoLaboralId,
                                          TipoDocumentoId tipoDocumentoId, String nombre,
                                          boolean tieneVencimiento, LocalDate fechaVencimiento) {
        return new DocumentoEmpleado(null, empleadoId, periodoLaboralId, tipoDocumentoId, nombre,
                tieneVencimiento, fechaVencimiento, EstadoDelDocumento.VIGENTE, null, null, null);
    }

    /**
     * Reconstrucción desde la base. A diferencia de {@code TipoDocumento.rehidratar}
     * (DEC-157), aquí SÍ pasa por el constructor que valida: la única
     * coherencia que comprueba —{@code tieneVencimiento} exige o prohíbe la
     * fecha— la garantiza también {@code ck_documento_vencimiento} en la base,
     * de modo que ninguna fila real puede incumplirla y la revalidación nunca
     * falla contra datos legítimos. No es el mismo caso que llevó a esa
     * decisión: allí la coherencia cruzaba una tabla de colección aparte que
     * ningún CHECK cubre.
     */
    public static DocumentoEmpleado rehidratar(DocumentoId id, EmpleadoId empleadoId, PeriodoLaboralId periodoLaboralId,
                                               TipoDocumentoId tipoDocumentoId, String nombre, boolean tieneVencimiento,
                                               LocalDate fechaVencimiento, EstadoDelDocumento estado, String motivoRetiro,
                                               EstadoDeFirma estadoFirma, String motivoRechazoFirma) {
        return new DocumentoEmpleado(Objects.requireNonNull(id, "Un documento rehidratado tiene identificador"),
                empleadoId, periodoLaboralId, tipoDocumentoId, nombre, tieneVencimiento, fechaVencimiento,
                estado, motivoRetiro, estadoFirma, motivoRechazoFirma);
    }

    /**
     * CU-021 FA-01 · una carga nueva del mismo tipo actualiza el nombre y el
     * vencimiento del documento existente; la versión del archivo la agrega
     * el repositorio por separado.
     *
     * <p>DEC-200: el estado de firma se borra. Se refería al archivo
     * anterior; el nuevo no se ha enviado a firma (si se envía, el evento lo
     * vuelve a marcar pendiente justo después).</p>
     */
    public void actualizarClasificacion(String nombreNuevo, boolean tieneVencimientoNuevo, LocalDate fechaVencimientoNueva) {
        exigirCoherenciaDeVencimiento(tieneVencimientoNuevo, fechaVencimientoNueva);
        this.nombre = exigirNombre(nombreNuevo);
        this.tieneVencimiento = tieneVencimientoNuevo;
        this.fechaVencimiento = fechaVencimientoNueva;
        this.estadoFirma = null;
        this.motivoRechazoFirma = null;
    }

    /** DEC-200 · el documento se envió a firma y el proveedor lo recibió. */
    public void marcarEnviadoAFirma() {
        this.estadoFirma = EstadoDeFirma.PENDIENTE;
        this.motivoRechazoFirma = null;
    }

    /**
     * DEC-200 · la solicitud de firma terminó. {@code motivoRechazo} se guarda
     * solo si el resultado es {@link EstadoDeFirma#RECHAZADO}; si el proveedor
     * no dio motivo se deja uno genérico (la base exige motivo con el rechazo).
     */
    public void registrarResultadoDeFirma(EstadoDeFirma resultado, String motivoRechazo) {
        Objects.requireNonNull(resultado, "El resultado de la firma es obligatorio");
        if (resultado == EstadoDeFirma.PENDIENTE) {
            throw new IllegalArgumentException("Un resultado de firma no puede ser PENDIENTE");
        }
        this.estadoFirma = resultado;
        this.motivoRechazoFirma = resultado == EstadoDeFirma.RECHAZADO
                ? Textos.obligatorio(motivoRechazo == null || motivoRechazo.isBlank()
                        ? "Rechazado por el firmante" : motivoRechazo, "el motivo del rechazo", MAXIMO_MOTIVO_FIRMA)
                : null;
    }

    /**
     * CU-029 · corregir únicamente el vencimiento, sin tocar el archivo.
     *
     * <p>Deliberadamente un método aparte de {@link #actualizarClasificacion},
     * aunque cambien los mismos dos campos: esa duplicación evita que una
     * corrección de fecha (CU-029) se confunda en la auditoría con un
     * reemplazo de documento (CU-021 FA-01) — son casos de uso distintos con
     * literales de auditoría distintos, y el llamador debe poder invocar
     * exactamente el que corresponde.</p>
     */
    public void corregirVencimiento(boolean tieneVencimientoNuevo, LocalDate fechaVencimientoNueva) {
        exigirCoherenciaDeVencimiento(tieneVencimientoNuevo, fechaVencimientoNueva);
        this.tieneVencimiento = tieneVencimientoNuevo;
        this.fechaVencimiento = fechaVencimientoNueva;
    }

    /** CU-026 · retirar de la vista activa. El archivo y sus versiones se conservan (RN-19). */
    public void retirarDeVista(String motivo) {
        if (estado == EstadoDelDocumento.RETIRADO_DE_VISTA) {
            throw new ReglaDeNegocioViolada("DOCUMENTO_YA_RETIRADO",
                    "El documento ya está retirado de la vista activa.");
        }
        this.motivoRetiro = Textos.obligatorio(motivo, "el motivo del retiro", MAXIMO_MOTIVO);
        this.estado = EstadoDelDocumento.RETIRADO_DE_VISTA;
    }

    /** DEC-031 · el vencimiento se deriva comparando con la fecha dada, nunca se almacena como estado. */
    public boolean estaVencido(LocalDate hoy) {
        return tieneVencimiento && fechaVencimiento != null && fechaVencimiento.isBefore(hoy);
    }

    private static String exigirNombre(String valor) {
        return Textos.obligatorio(valor, "el nombre del documento", MAXIMO_NOMBRE);
    }

    private static void exigirCoherenciaDeVencimiento(boolean tieneVencimiento, LocalDate fechaVencimiento) {
        if (tieneVencimiento != (fechaVencimiento != null)) {
            throw new ReglaDeNegocioViolada("VENCIMIENTO_INCOHERENTE",
                    "Un documento marcado con vencimiento debe tener fecha, y uno sin marcar no puede tenerla "
                    + "(CU-021 FE-02, CU-029 FE-01).");
        }
    }

    public Optional<DocumentoId> id()             { return Optional.ofNullable(id); }
    public EmpleadoId empleadoId()                { return empleadoId; }
    public PeriodoLaboralId periodoLaboralId()    { return periodoLaboralId; }
    public Optional<TipoDocumentoId> tipoDocumentoId() { return Optional.ofNullable(tipoDocumentoId); }
    public String nombre()                        { return nombre; }
    public boolean tieneVencimiento()             { return tieneVencimiento; }
    public Optional<LocalDate> fechaVencimiento() { return Optional.ofNullable(fechaVencimiento); }
    public EstadoDelDocumento estado()            { return estado; }
    public Optional<String> motivoRetiro()        { return Optional.ofNullable(motivoRetiro); }
    public boolean estaVigente()                  { return estado == EstadoDelDocumento.VIGENTE; }
    public Optional<EstadoDeFirma> estadoFirma()  { return Optional.ofNullable(estadoFirma); }
    public Optional<String> motivoRechazoFirma()  { return Optional.ofNullable(motivoRechazoFirma); }

    @Override
    public String toString() {
        return "DocumentoEmpleado[" + (id == null ? "nuevo" : id) + " empleado=" + empleadoId
                + " tipo=" + tipoDocumentoId + " " + estado + "]";
    }
}
