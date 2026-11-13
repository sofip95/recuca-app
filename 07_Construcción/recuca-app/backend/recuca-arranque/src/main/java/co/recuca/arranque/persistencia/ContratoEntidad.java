package co.recuca.arranque.persistencia;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.LocalDate;

/**
 * Reflejo JPA de {@code contratos.contrato} (CU-031).
 *
 * <p>{@code pendiente_de_firma}, {@code estado_firma} y {@code
 * motivo_rechazo_firma} son el reflejo de la firma digital (CU-035, V26,
 * DEC-200). No mapea {@code vigencia} ni {@code fecha_fin_periodo_de_prueba}
 * (columnas generadas por la base; el dominio recalcula esta última desde
 * {@code fecha_inicio}/{@code duracion_periodo_de_prueba}/{@code
 * unidad_periodo_de_prueba}, V25, así que mapearla sería una segunda fuente
 * de verdad). Clase distinta del agregado {@code Contrato}, mismo motivo
 * que en M02 y M03: el agregado no tiene constructor sin argumentos ni
 * mutadores sueltos.</p>
 *
 * <p>Las cinco columnas {@code archivo_*} (V18) son el documento real del
 * contrato, subido a mano por el administrador — no las de {@code
 * contratos.documento_contrato}, que exige una plantilla (CU-034/036, fuera
 * de alcance, DEC-097) y no se mapea en ningún lado todavía.</p>
 */
@Entity
@Table(name = "contrato", schema = "contratos")
public class ContratoEntidad {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "empleado_id", nullable = false)
    private Long empleadoId;

    @Column(name = "periodo_laboral_id", nullable = false)
    private Long periodoLaboralId;

    @Column(name = "tipo", nullable = false, length = 40)
    private String tipo;

    @Column(name = "cargo_id", nullable = false)
    private Long cargoId;

    @Column(name = "area_dependencia", nullable = false, length = 120)
    private String areaDependencia;

    @Column(name = "fecha_inicio", nullable = false)
    private LocalDate fechaInicio;

    @Column(name = "tiene_vencimiento", nullable = false)
    private boolean tieneVencimiento;

    @Column(name = "fecha_terminacion")
    private LocalDate fechaTerminacion;

    @Column(name = "tiene_periodo_de_prueba", nullable = false)
    private boolean tienePeriodoDePrueba;

    @Column(name = "duracion_periodo_de_prueba")
    private Integer duracionPeriodoDePrueba;

    @Column(name = "unidad_periodo_de_prueba", length = 20)
    private String unidadPeriodoDePrueba;

    @Column(name = "estado", nullable = false, length = 30)
    private String estado;

    @Column(name = "motivo_terminacion", length = 30)
    private String motivoTerminacion;

    @Column(name = "fecha_terminacion_efectiva")
    private LocalDate fechaTerminacionEfectiva;

    @Column(name = "contrato_anterior_id")
    private Long contratoAnteriorId;

    @Column(name = "archivo_ruta", length = 500)
    private String archivoRuta;

    @Column(name = "archivo_nombre_original")
    private String archivoNombreOriginal;

    @Column(name = "archivo_formato", length = 10)
    private String archivoFormato;

    @Column(name = "archivo_tamano_bytes")
    private Long archivoTamanoBytes;

    @Column(name = "archivo_hash", length = 64)
    @JdbcTypeCode(SqlTypes.CHAR)
    private String archivoHash;

    @Column(name = "pendiente_de_firma", nullable = false)
    private boolean pendienteDeFirma;

    @Column(name = "estado_firma", length = 20)
    private String estadoFirma;

    @Column(name = "motivo_rechazo_firma", length = 1000)
    private String motivoRechazoFirma;

    public Long getId()                              { return id; }
    public Long getEmpleadoId()                      { return empleadoId; }
    public void setEmpleadoId(Long v)                { this.empleadoId = v; }
    public Long getPeriodoLaboralId()                { return periodoLaboralId; }
    public void setPeriodoLaboralId(Long v)          { this.periodoLaboralId = v; }
    public String getTipo()                          { return tipo; }
    public void setTipo(String v)                    { this.tipo = v; }
    public Long getCargoId()                         { return cargoId; }
    public void setCargoId(Long v)                   { this.cargoId = v; }
    public String getAreaDependencia()               { return areaDependencia; }
    public void setAreaDependencia(String v)         { this.areaDependencia = v; }
    public LocalDate getFechaInicio()                { return fechaInicio; }
    public void setFechaInicio(LocalDate v)          { this.fechaInicio = v; }
    public boolean isTieneVencimiento()              { return tieneVencimiento; }
    public void setTieneVencimiento(boolean v)       { this.tieneVencimiento = v; }
    public LocalDate getFechaTerminacion()           { return fechaTerminacion; }
    public void setFechaTerminacion(LocalDate v)     { this.fechaTerminacion = v; }
    public boolean isTienePeriodoDePrueba()          { return tienePeriodoDePrueba; }
    public void setTienePeriodoDePrueba(boolean v)   { this.tienePeriodoDePrueba = v; }
    public Integer getDuracionPeriodoDePrueba()      { return duracionPeriodoDePrueba; }
    public void setDuracionPeriodoDePrueba(Integer v) { this.duracionPeriodoDePrueba = v; }
    public String getUnidadPeriodoDePrueba()         { return unidadPeriodoDePrueba; }
    public void setUnidadPeriodoDePrueba(String v)   { this.unidadPeriodoDePrueba = v; }
    public String getEstado()                        { return estado; }
    public void setEstado(String v)                  { this.estado = v; }
    public String getMotivoTerminacion()             { return motivoTerminacion; }
    public void setMotivoTerminacion(String v)       { this.motivoTerminacion = v; }
    public LocalDate getFechaTerminacionEfectiva()   { return fechaTerminacionEfectiva; }
    public void setFechaTerminacionEfectiva(LocalDate v) { this.fechaTerminacionEfectiva = v; }
    public Long getContratoAnteriorId()              { return contratoAnteriorId; }
    public void setContratoAnteriorId(Long v)        { this.contratoAnteriorId = v; }
    public String getArchivoRuta()                   { return archivoRuta; }
    public void setArchivoRuta(String v)             { this.archivoRuta = v; }
    public String getArchivoNombreOriginal()         { return archivoNombreOriginal; }
    public void setArchivoNombreOriginal(String v)   { this.archivoNombreOriginal = v; }
    public String getArchivoFormato()                { return archivoFormato; }
    public void setArchivoFormato(String v)          { this.archivoFormato = v; }
    public Long getArchivoTamanoBytes()              { return archivoTamanoBytes; }
    public void setArchivoTamanoBytes(Long v)        { this.archivoTamanoBytes = v; }
    public String getArchivoHash()                   { return archivoHash; }
    public void setArchivoHash(String v)             { this.archivoHash = v; }
    public boolean isPendienteDeFirma()              { return pendienteDeFirma; }
    public void setPendienteDeFirma(boolean v)       { this.pendienteDeFirma = v; }
    public String getEstadoFirma()                   { return estadoFirma; }
    public void setEstadoFirma(String v)             { this.estadoFirma = v; }
    public String getMotivoRechazoFirma()            { return motivoRechazoFirma; }
    public void setMotivoRechazoFirma(String v)      { this.motivoRechazoFirma = v; }
}
