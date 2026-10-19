package co.recuca.firma.dominio;

import co.recuca.compartido.dominio.ArchivoAlmacenado;
import co.recuca.compartido.dominio.CuentaAccesoId;
import co.recuca.compartido.dominio.ReglaDeNegocioViolada;

import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Un documento puesto en circulación para su firma (RF-FIR-01, CU-122).
 *
 * <p>La referencia al documento es <b>polimórfica</b> ({@code documentoTipo} +
 * {@code documentoId}, sin clave foránea): este módulo no depende de
 * {@code documental} ni de {@code contratos} (Arquitectura.md §3). Quien
 * invoca {@link #enviar} ya tiene los bytes del documento; este agregado solo
 * conserva la referencia para mostrarla y auditarla.</p>
 */
public final class SolicitudDeFirma {

    private final SolicitudDeFirmaId id;
    private final String documentoTipo;
    private final long documentoId;
    private EstadoDeLaSolicitud estado;
    private final boolean ordenSecuencial;
    private final List<Firmante> firmantes;
    private final Instant enviadaEn;
    private final CuentaAccesoId enviadaPor;
    private String referenciaProveedor;
    private String detalleFallo;
    private final String nombreDocumento;
    private final ArchivoAlmacenado archivo;

    private SolicitudDeFirma(SolicitudDeFirmaId id, String documentoTipo, long documentoId,
                             EstadoDeLaSolicitud estado, boolean ordenSecuencial, List<Firmante> firmantes,
                             Instant enviadaEn, CuentaAccesoId enviadaPor, String referenciaProveedor,
                             String detalleFallo, String nombreDocumento, ArchivoAlmacenado archivo) {
        this.documentoTipo = Textos.obligatorio(documentoTipo, "tipo de documento", 30);
        if (documentoId <= 0) {
            throw new ReglaDeNegocioViolada("DOCUMENTO_INVALIDO", "El identificador del documento debe ser positivo.");
        }
        if (firmantes == null || firmantes.isEmpty()) {
            throw new ReglaDeNegocioViolada("SIN_FIRMANTES",
                    "Una solicitud de firma necesita al menos un firmante.");
        }
        this.id = id;
        this.documentoId = documentoId;
        this.estado = Objects.requireNonNull(estado, "El estado de la solicitud es obligatorio");
        this.ordenSecuencial = ordenSecuencial;
        this.firmantes = List.copyOf(firmantes);
        this.enviadaEn = Objects.requireNonNull(enviadaEn, "El instante de envío es obligatorio");
        this.enviadaPor = Objects.requireNonNull(enviadaPor, "Quién envía la solicitud es obligatorio");
        this.referenciaProveedor = referenciaProveedor;
        this.detalleFallo = detalleFallo;
        this.nombreDocumento = nombreDocumento;
        this.archivo = archivo;
    }

    /**
     * Alta de una solicitud recién enviada con éxito al proveedor (CU-122 paso 6).
     *
     * @param referenciaProveedor el identificador que el proveedor asignó al documento
     *                            (INV-FIR-06: permite verificar su estado antes de
     *                            darla por fallida).
     * @param nombreDocumento etiqueta legible, libre; {@code null} si quien envía no la dio.
     * @param archivo copia propia de Recuca del documento enviado (independiente de lo que
     *                conserve el proveedor), siempre presente desde V17.
     */
    public static SolicitudDeFirma enviada(String documentoTipo, long documentoId, boolean ordenSecuencial,
                                           List<Firmante> firmantes, Instant enviadaEn, CuentaAccesoId enviadaPor,
                                           String referenciaProveedor, String nombreDocumento,
                                           ArchivoAlmacenado archivo) {
        return new SolicitudDeFirma(null, documentoTipo, documentoId,
                EstadoDeLaSolicitud.PENDIENTE_DE_FIRMA, ordenSecuencial, firmantes, enviadaEn, enviadaPor,
                Textos.obligatorio(referenciaProveedor, "referencia del proveedor", 200), null,
                nombreDocumento, archivo);
    }

    /** Alta de un intento fallido (CU-122 FE-03): nunca estuvo pendiente de firma. */
    public static SolicitudDeFirma fallida(String documentoTipo, long documentoId, boolean ordenSecuencial,
                                           List<Firmante> firmantes, Instant enviadaEn, CuentaAccesoId enviadaPor,
                                           String detalleFallo, String nombreDocumento, ArchivoAlmacenado archivo) {
        return new SolicitudDeFirma(null, documentoTipo, documentoId, EstadoDeLaSolicitud.FALLIDA,
                ordenSecuencial, firmantes, enviadaEn, enviadaPor, null,
                Textos.obligatorio(detalleFallo, "detalle del fallo", 1000), nombreDocumento, archivo);
    }

    /** Reconstrucción desde persistencia. */
    public static SolicitudDeFirma existente(SolicitudDeFirmaId id, String documentoTipo, long documentoId,
                                             EstadoDeLaSolicitud estado, boolean ordenSecuencial,
                                             List<Firmante> firmantes, Instant enviadaEn, CuentaAccesoId enviadaPor,
                                             String referenciaProveedor, String detalleFallo,
                                             String nombreDocumento, ArchivoAlmacenado archivo) {
        return new SolicitudDeFirma(Objects.requireNonNull(id, "El id es obligatorio al reconstruir"),
                documentoTipo, documentoId, estado, ordenSecuencial, firmantes, enviadaEn, enviadaPor,
                referenciaProveedor, detalleFallo, nombreDocumento, archivo);
    }

    /**
     * Marca la solicitud como firmada (CU-123 paso 7, criterio 4).
     *
     * <p>Solo legal cuando <b>todos</b> los firmantes están {@code FIRMADO}:
     * un documento con varios firmantes no queda firmado a medias.</p>
     */
    public void marcarComoFirmada() {
        if (estado != EstadoDeLaSolicitud.PENDIENTE_DE_FIRMA) {
            throw new ReglaDeNegocioViolada("SOLICITUD_NO_PENDIENTE",
                    "Solo una solicitud pendiente de firma puede marcarse como firmada.");
        }
        boolean todosFirmaron = firmantes.stream().allMatch(Firmante::firmado);
        if (!todosFirmaron) {
            throw new ReglaDeNegocioViolada("FALTAN_FIRMANTES",
                    "No todos los firmantes han firmado todavía.");
        }
        this.estado = EstadoDeLaSolicitud.FIRMADO;
    }

    /** El firmante rechazó (CU-123 FA-01): la solicitud queda rechazada, nunca se elimina (RN-19). */
    public void registrarRechazo(CuentaAccesoId cuentaId, String motivo) {
        if (estado != EstadoDeLaSolicitud.PENDIENTE_DE_FIRMA) {
            throw new ReglaDeNegocioViolada("SOLICITUD_NO_PENDIENTE",
                    "Solo una solicitud pendiente de firma puede recibir un rechazo.");
        }
        firmante(cuentaId).registrarRechazo(motivo);
        this.estado = EstadoDeLaSolicitud.RECHAZADO;
    }

    /**
     * Cancela la solicitud completa como efecto del retiro de un firmante (RN-14).
     *
     * <p>Cancela la solicitud entera, no solo al firmante retirado: una
     * solicitud con un firmante que ya no puede firmar no tiene sentido
     * seguir circulando para los demás.</p>
     */
    public void cancelarPorRetiro() {
        if (estado != EstadoDeLaSolicitud.PENDIENTE_DE_FIRMA) {
            return;
        }
        firmantes.forEach(Firmante::cancelarPorRetiro);
        this.estado = EstadoDeLaSolicitud.CANCELADA_POR_RETIRO;
    }

    private Firmante firmante(CuentaAccesoId cuentaId) {
        return firmantes.stream()
                .filter(f -> f.cuentaId().equals(cuentaId))
                .findFirst()
                .orElseThrow(() -> new ReglaDeNegocioViolada("FIRMANTE_NO_PERTENECE",
                        "La cuenta " + cuentaId + " no es firmante de esta solicitud."));
    }

    public Optional<SolicitudDeFirmaId> id() {
        return Optional.ofNullable(id);
    }

    public String documentoTipo() {
        return documentoTipo;
    }

    public long documentoId() {
        return documentoId;
    }

    public EstadoDeLaSolicitud estado() {
        return estado;
    }

    public boolean ordenSecuencial() {
        return ordenSecuencial;
    }

    public List<Firmante> firmantes() {
        return firmantes;
    }

    public Instant enviadaEn() {
        return enviadaEn;
    }

    public CuentaAccesoId enviadaPor() {
        return enviadaPor;
    }

    public Optional<String> referenciaProveedor() {
        return Optional.ofNullable(referenciaProveedor);
    }

    public Optional<String> detalleFallo() {
        return Optional.ofNullable(detalleFallo);
    }

    public Optional<String> nombreDocumento() {
        return Optional.ofNullable(nombreDocumento);
    }

    /** {@code empty} solo para solicitudes previas a V17, que nunca guardaron copia propia. */
    public Optional<ArchivoAlmacenado> archivo() {
        return Optional.ofNullable(archivo);
    }
}
