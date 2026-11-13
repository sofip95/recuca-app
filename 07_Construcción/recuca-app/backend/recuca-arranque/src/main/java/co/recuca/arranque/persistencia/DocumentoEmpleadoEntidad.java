package co.recuca.arranque.persistencia;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.LocalDate;

/**
 * Reflejo JPA de {@code documental.documento_empleado} (CU-021).
 *
 * <p>Clase distinta del agregado {@code DocumentoEmpleado}, mismo motivo que
 * en M02 y en {@code TipoDocumentoEntidad}: el agregado no tiene constructor
 * sin argumentos ni mutadores sueltos.</p>
 */
@Entity
@Table(name = "documento_empleado", schema = "documental")
public class DocumentoEmpleadoEntidad {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "empleado_id", nullable = false)
    private Long empleadoId;

    @Column(name = "periodo_laboral_id", nullable = false)
    private Long periodoLaboralId;

    /** Nulo cuando el documento es «Otro»: una carga con nombre libre, sin tipo del catálogo (CU-021 FA-04). */
    @Column(name = "tipo_documento_id")
    private Long tipoDocumentoId;

    @Column(name = "nombre", nullable = false, length = 255)
    private String nombre;

    @Column(name = "tiene_vencimiento", nullable = false)
    private boolean tieneVencimiento;

    @Column(name = "fecha_vencimiento")
    private LocalDate fechaVencimiento;

    @Column(name = "estado", nullable = false, length = 20)
    private String estado;

    @Column(name = "motivo_retiro", length = 500)
    private String motivoRetiro;

    /** Reflejo de la firma digital (V26, DEC-200); nulo si nunca se envió a firma. */
    @Column(name = "estado_firma", length = 20)
    private String estadoFirma;

    @Column(name = "motivo_rechazo_firma", length = 1000)
    private String motivoRechazoFirma;

    public Long getId()                       { return id; }
    public Long getEmpleadoId()               { return empleadoId; }
    public void setEmpleadoId(Long v)         { this.empleadoId = v; }
    public Long getPeriodoLaboralId()         { return periodoLaboralId; }
    public void setPeriodoLaboralId(Long v)   { this.periodoLaboralId = v; }
    public Long getTipoDocumentoId()          { return tipoDocumentoId; }
    public void setTipoDocumentoId(Long v)    { this.tipoDocumentoId = v; }
    public String getNombre()                 { return nombre; }
    public void setNombre(String v)           { this.nombre = v; }
    public boolean isTieneVencimiento()       { return tieneVencimiento; }
    public void setTieneVencimiento(boolean v){ this.tieneVencimiento = v; }
    public LocalDate getFechaVencimiento()    { return fechaVencimiento; }
    public void setFechaVencimiento(LocalDate v) { this.fechaVencimiento = v; }
    public String getEstado()                 { return estado; }
    public void setEstado(String v)           { this.estado = v; }
    public String getMotivoRetiro()           { return motivoRetiro; }
    public void setMotivoRetiro(String v)     { this.motivoRetiro = v; }
    public String getEstadoFirma()            { return estadoFirma; }
    public void setEstadoFirma(String v)      { this.estadoFirma = v; }
    public String getMotivoRechazoFirma()     { return motivoRechazoFirma; }
    public void setMotivoRechazoFirma(String v) { this.motivoRechazoFirma = v; }
}
