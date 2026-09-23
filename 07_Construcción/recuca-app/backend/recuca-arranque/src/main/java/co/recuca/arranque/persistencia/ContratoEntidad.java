package co.recuca.arranque.persistencia;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.LocalDate;

/**
 * Reflejo JPA de {@code contratos.contrato} (CU-031).
 *
 * <p>No mapea {@code pendiente_de_firma} (tiene valor por omisión, CU-035 no
 * construido este ciclo) ni {@code vigencia} (columna generada por la base,
 * solo existe para sostener {@code ex_contrato_sin_traslape}; ningún caso de
 * uso la lee). Clase distinta del agregado {@code Contrato}, mismo motivo
 * que en M02 y M03: el agregado no tiene constructor sin argumentos ni
 * mutadores sueltos.</p>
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

    @Column(name = "estado", nullable = false, length = 30)
    private String estado;

    @Column(name = "motivo_terminacion", length = 30)
    private String motivoTerminacion;

    @Column(name = "fecha_terminacion_efectiva")
    private LocalDate fechaTerminacionEfectiva;

    @Column(name = "contrato_anterior_id")
    private Long contratoAnteriorId;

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
    public String getEstado()                        { return estado; }
    public void setEstado(String v)                  { this.estado = v; }
    public String getMotivoTerminacion()             { return motivoTerminacion; }
    public void setMotivoTerminacion(String v)       { this.motivoTerminacion = v; }
    public LocalDate getFechaTerminacionEfectiva()   { return fechaTerminacionEfectiva; }
    public void setFechaTerminacionEfectiva(LocalDate v) { this.fechaTerminacionEfectiva = v; }
    public Long getContratoAnteriorId()              { return contratoAnteriorId; }
    public void setContratoAnteriorId(Long v)        { this.contratoAnteriorId = v; }
}
