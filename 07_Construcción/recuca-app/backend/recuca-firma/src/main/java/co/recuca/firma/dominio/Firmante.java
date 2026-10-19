package co.recuca.firma.dominio;

import co.recuca.compartido.dominio.CuentaAccesoId;
import co.recuca.compartido.dominio.ReglaDeNegocioViolada;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

/**
 * Un firmante de una {@link SolicitudDeFirma}, con su orden, su estado y su
 * evidencia embebida (RF-FIR-02).
 *
 * <p>Se referencia por {@link CuentaAccesoId} y no por un identificador de
 * empleado: el administrador también firma (CU-123 FA-02) y su cuenta puede
 * no tener empleado asociado (comentario de {@code firma.firmante} en
 * V7__contextos_biblioteca_matrices_firma.sql).</p>
 *
 * <p>INV-FIR-11/INV-FTE-01/02 viven aquí: la base solo garantiza la
 * <b>forma</b> (el estado y la evidencia no pueden estar en contradicción),
 * no la <b>transición</b>. {@link #registrarResultadoDelProveedor} es el
 * único punto por el que un firmante pasa de {@code PENDIENTE} a un estado
 * final, y rechaza hacerlo dos veces.</p>
 */
public final class Firmante {

    private final CuentaAccesoId cuentaId;
    private final int orden;
    private EstadoIndividualDeFirma estado;
    private Instant notificadoEn;
    private EvidenciaDeFirma evidencia;
    private String motivoRechazo;

    private Firmante(CuentaAccesoId cuentaId, int orden, EstadoIndividualDeFirma estado,
                     Instant notificadoEn, EvidenciaDeFirma evidencia, String motivoRechazo) {
        this.cuentaId = Objects.requireNonNull(cuentaId, "La cuenta del firmante es obligatoria");
        if (orden < 1) {
            throw new ReglaDeNegocioViolada("ORDEN_INVALIDO", "El orden del firmante debe ser al menos 1.");
        }
        this.orden = orden;
        this.estado = Objects.requireNonNull(estado, "El estado del firmante es obligatorio");
        this.notificadoEn = notificadoEn;
        this.evidencia = evidencia;
        this.motivoRechazo = motivoRechazo;
    }

    /** Alta de un firmante recién notificado (CU-122 paso 7), todavía sin resolver. */
    public static Firmante nuevo(CuentaAccesoId cuentaId, int orden, Instant notificadoEn) {
        return new Firmante(cuentaId, orden, EstadoIndividualDeFirma.PENDIENTE, notificadoEn, null, null);
    }

    /** Reconstrucción desde persistencia, con el estado que ya tenga. */
    public static Firmante existente(CuentaAccesoId cuentaId, int orden, EstadoIndividualDeFirma estado,
                                     Instant notificadoEn, EvidenciaDeFirma evidencia, String motivoRechazo) {
        return new Firmante(cuentaId, orden, estado, notificadoEn, evidencia, motivoRechazo);
    }

    /**
     * Registra que el proveedor reporta la firma aplicada (CU-123 paso 6).
     *
     * <p>Solo legal sobre un firmante {@code PENDIENTE}: un firmante ya
     * {@code FIRMADO} o {@code RECHAZADO} es un hecho consumado (RN-19,
     * INV-FIR-11) y el sondeo que reconsulta el mismo documento más de una
     * vez no debe poder sobrescribirlo.</p>
     */
    public void registrarFirma(EvidenciaDeFirma evidencia) {
        exigirPendiente();
        this.estado = EstadoIndividualDeFirma.FIRMADO;
        this.evidencia = Objects.requireNonNull(evidencia, "La evidencia de la firma es obligatoria");
    }

    /** Registra el rechazo del firmante, con su motivo (CU-123 FA-01). */
    public void registrarRechazo(String motivo) {
        exigirPendiente();
        this.motivoRechazo = Textos.obligatorio(motivo, "motivo del rechazo", 1000);
        this.estado = EstadoIndividualDeFirma.RECHAZADO;
    }

    /** Cancela al firmante como efecto del retiro de un empleado (RN-14). Idempotente si ya está resuelto. */
    public void cancelarPorRetiro() {
        if (estado == EstadoIndividualDeFirma.PENDIENTE) {
            this.estado = EstadoIndividualDeFirma.CANCELADO;
        }
    }

    private void exigirPendiente() {
        if (estado != EstadoIndividualDeFirma.PENDIENTE) {
            throw new ReglaDeNegocioViolada("FIRMANTE_YA_RESUELTO",
                    "El firmante " + cuentaId + " ya está en estado " + estado
                    + "; su evidencia es inmutable (INV-FIR-11) y no puede resolverse de nuevo.");
        }
    }

    public CuentaAccesoId cuentaId() {
        return cuentaId;
    }

    public int orden() {
        return orden;
    }

    public EstadoIndividualDeFirma estado() {
        return estado;
    }

    public Optional<Instant> notificadoEn() {
        return Optional.ofNullable(notificadoEn);
    }

    public Optional<EvidenciaDeFirma> evidencia() {
        return Optional.ofNullable(evidencia);
    }

    public Optional<String> motivoRechazo() {
        return Optional.ofNullable(motivoRechazo);
    }

    public boolean firmado() {
        return estado == EstadoIndividualDeFirma.FIRMADO;
    }
}
