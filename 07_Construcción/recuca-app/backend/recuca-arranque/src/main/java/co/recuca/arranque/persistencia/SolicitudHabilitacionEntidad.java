package co.recuca.arranque.persistencia;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * Reflejo JPA de {@code empleados.solicitud_habilitacion}, en su tipo
 * {@code ACTUALIZACION_DE_DATOS}.
 *
 * <p>Clase distinta del agregado {@code SolicitudDeActualizacion} (DEC-061): el
 * agregado no tiene constructor sin argumentos ni mutadores sueltos, que es lo
 * que impide reabrir una solicitud ya resuelta, y anotarlo obligaría a
 * devolvérselos.</p>
 *
 * <h2>Los campos van como {@code @ElementCollection}, no como entidad propia</h2>
 *
 * <p>{@code empleados.solicitud_campo} es una tabla de colección pura: dos claves
 * foráneas que juntas son la primaria, sin ningún atributo propio y sin vida
 * fuera de su solicitud. Modelarla como entidad exigiría una clase de
 * identificador compuesto y un repositorio para algo que nadie consulta por
 * separado.</p>
 *
 * <p>Se guardan los <b>identificadores</b> de {@code campo_empleado} y no sus
 * códigos porque eso es lo que la clave foránea exige, y la traducción a códigos
 * —que es lo que el dominio maneja— la hace {@link SolicitudAdaptador} contra el
 * catálogo. Guardar el código aquí duplicaría el catálogo y permitiría solicitudes
 * sobre campos que no existen.</p>
 *
 * <p>{@code tipo_documento_id} no se mapea: {@code ck_solicitud_documento} exige
 * que sea nulo salvo en las de carga de documento, que son de M03. No tenerlo es
 * la forma más simple de no poder diligenciarlo por error.</p>
 */
@Entity
@Table(name = "solicitud_habilitacion", schema = "empleados")
public class SolicitudHabilitacionEntidad {

    /** El único tipo que esta entidad representa (DEC-037). */
    public static final String TIPO_ACTUALIZACION = "ACTUALIZACION_DE_DATOS";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "empleado_id", nullable = false)
    private Long empleadoId;

    @Column(name = "periodo_laboral_id", nullable = false)
    private Long periodoLaboralId;

    @Column(name = "tipo", nullable = false, length = 30)
    private String tipo = TIPO_ACTUALIZACION;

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

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "solicitud_campo", schema = "empleados",
            joinColumns = @JoinColumn(name = "solicitud_habilitacion_id"))
    @Column(name = "campo_empleado_id", nullable = false)
    private Set<Long> camposIds = new LinkedHashSet<>();

    public Long getId()                    { return id; }
    public Long getEmpleadoId()            { return empleadoId; }
    public Long getPeriodoLaboralId()      { return periodoLaboralId; }
    public String getTipo()                { return tipo; }
    public String getOrigen()              { return origen; }
    public String getEstado()              { return estado; }
    public String getObservacion()         { return observacion; }
    public String getMotivoEmpleado()      { return motivoEmpleado; }
    public String getMotivoResolucion()    { return motivoResolucion; }
    public Instant getCreadaEn()           { return creadaEn; }
    public Instant getResueltaEn()         { return resueltaEn; }
    public Instant getAtendidaEn()         { return atendidaEn; }
    public Set<Long> getCamposIds()        { return camposIds; }

    public void setEmpleadoId(Long v)         { this.empleadoId = v; }
    public void setPeriodoLaboralId(Long v)   { this.periodoLaboralId = v; }
    public void setOrigen(String v)           { this.origen = v; }
    public void setEstado(String v)           { this.estado = v; }
    public void setObservacion(String v)      { this.observacion = v; }
    public void setMotivoEmpleado(String v)   { this.motivoEmpleado = v; }
    public void setMotivoResolucion(String v) { this.motivoResolucion = v; }
    public void setCreadaEn(Instant v)        { this.creadaEn = v; }
    public void setResueltaEn(Instant v)      { this.resueltaEn = v; }
    public void setAtendidaEn(Instant v)      { this.atendidaEn = v; }
    public void setCamposIds(Set<Long> v)     { this.camposIds = v; }
}
