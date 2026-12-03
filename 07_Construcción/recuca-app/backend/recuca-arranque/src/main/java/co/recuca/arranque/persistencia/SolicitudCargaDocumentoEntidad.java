package co.recuca.arranque.persistencia;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

/**
 * Reflejo JPA de {@code empleados.solicitud_habilitacion}, en su tipo
 * {@code CARGA_DE_DOCUMENTO} (CU-022 a CU-025).
 *
 * <p>Clase distinta de {@code SolicitudHabilitacionEntidad} (M02), que mapea
 * la misma tabla en su tipo {@code ACTUALIZACION_DE_DATOS} (DEC-037): cada
 * entidad JPA mapea un subconjunto de filas por el valor fijo de {@code tipo},
 * igual que los dos agregados de dominio son distintos aunque compartan
 * tabla. {@code campos} (la colección de M02, tabla {@code solicitud_campo})
 * no se mapea aquí: ninguna fila de tipo {@code CARGA_DE_DOCUMENTO} la usa, y
 * no tenerla es la forma más simple de no poder diligenciarla por error.
 * {@code tipo_documento_id} y {@code nombre_documento} son mutuamente
 * excluyentes (V23, «Otro»): exactamente uno de los dos está presente,
 * {@code ck_solicitud_documento_exclusivo} lo exige en la base.</p>
 */
@Entity
@Table(name = "solicitud_habilitacion", schema = "empleados")
public class SolicitudCargaDocumentoEntidad {

    /** El único tipo que esta entidad representa (DEC-037). */
    public static final String TIPO_CARGA_DE_DOCUMENTO = "CARGA_DE_DOCUMENTO";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "empleado_id", nullable = false)
    private Long empleadoId;

    @Column(name = "periodo_laboral_id", nullable = false)
    private Long periodoLaboralId;

    @Column(name = "tipo", nullable = false, length = 30)
    private String tipo = TIPO_CARGA_DE_DOCUMENTO;

    @Column(name = "tipo_documento_id")
    private Long tipoDocumentoId;

    @Column(name = "nombre_documento", length = 255)
    private String nombreDocumento;

    @Column(name = "origen", nullable = false, length = 15)
    private String origen;

    @Column(name = "estado", nullable = false, length = 25)
    private String estado;

    @Column(name = "observacion", length = 500)
    private String observacion;

    @Column(name = "motivo_empleado", length = 500)
    private String motivoEmpleado;

    @Column(name = "motivo_resolucion", length = 500)
    private String motivoResolucion;

    @Column(name = "creada_en", nullable = false)
    private Instant creadaEn;

    @Column(name = "resuelta_en")
    private Instant resueltaEn;

    @Column(name = "atendida_en")
    private Instant atendidaEn;

    public Long getId()                    { return id; }
    public Long getEmpleadoId()            { return empleadoId; }
    public Long getPeriodoLaboralId()      { return periodoLaboralId; }
    public String getTipo()                { return tipo; }
    public Long getTipoDocumentoId()       { return tipoDocumentoId; }
    public String getNombreDocumento()     { return nombreDocumento; }
    public String getOrigen()              { return origen; }
    public String getEstado()              { return estado; }
    public String getObservacion()         { return observacion; }
    public String getMotivoEmpleado()      { return motivoEmpleado; }
    public String getMotivoResolucion()    { return motivoResolucion; }
    public Instant getCreadaEn()           { return creadaEn; }
    public Instant getResueltaEn()         { return resueltaEn; }
    public Instant getAtendidaEn()         { return atendidaEn; }

    public void setEmpleadoId(Long v)         { this.empleadoId = v; }
    public void setPeriodoLaboralId(Long v)   { this.periodoLaboralId = v; }
    public void setTipoDocumentoId(Long v)    { this.tipoDocumentoId = v; }
    public void setNombreDocumento(String v)  { this.nombreDocumento = v; }
    public void setOrigen(String v)           { this.origen = v; }
    public void setEstado(String v)           { this.estado = v; }
    public void setObservacion(String v)      { this.observacion = v; }
    public void setMotivoEmpleado(String v)   { this.motivoEmpleado = v; }
    public void setMotivoResolucion(String v) { this.motivoResolucion = v; }
    public void setCreadaEn(Instant v)        { this.creadaEn = v; }
    public void setResueltaEn(Instant v)      { this.resueltaEn = v; }
    public void setAtendidaEn(Instant v)      { this.atendidaEn = v; }
}
