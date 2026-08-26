package co.recuca.arranque.persistencia;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.LocalDate;

/**
 * Reflejo JPA de {@code empleados.periodo_laboral}.
 *
 * <p>Clase distinta del agregado {@code PeriodoLaboral} (DEC-061): anotar el
 * agregado obligaría a darle constructor sin argumentos y campos mutables por
 * reflexión, y son justo los huecos que cierra para que un periodo cerrado no
 * pueda reabrirse (RN-13).</p>
 *
 * <p>La relación con el empleado se guarda como identificador desnudo y no como
 * {@code @ManyToOne}: la ficha del empleado no es una entidad JPA —la persiste
 * {@link EmpleadoAdaptador} con JDBC por la columna cifrada— y una asociación
 * apuntaría a algo que Hibernate no conoce.</p>
 */
@Entity
@Table(name = "periodo_laboral", schema = "empleados")
public class PeriodoLaboralEntidad {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "empleado_id", nullable = false)
    private Long empleadoId;

    @Column(name = "numero_vinculo", nullable = false)
    private Short numeroVinculo;

    @Column(name = "fecha_inicio", nullable = false)
    private LocalDate fechaInicio;

    @Column(name = "estado", nullable = false, length = 10)
    private String estado;

    @Column(name = "fecha_retiro")
    private LocalDate fechaRetiro;

    @Column(name = "motivo_retiro", length = 20)
    private String motivoRetiro;

    @Column(name = "observaciones_retiro", length = 500)
    private String observacionesRetiro;

    public Long getId()                      { return id; }
    public void setId(Long v)                { this.id = v; }
    public Long getEmpleadoId()              { return empleadoId; }
    public void setEmpleadoId(Long v)        { this.empleadoId = v; }
    public Short getNumeroVinculo()          { return numeroVinculo; }
    public void setNumeroVinculo(Short v)    { this.numeroVinculo = v; }
    public LocalDate getFechaInicio()        { return fechaInicio; }
    public void setFechaInicio(LocalDate v)  { this.fechaInicio = v; }
    public String getEstado()                { return estado; }
    public void setEstado(String v)          { this.estado = v; }
    public LocalDate getFechaRetiro()        { return fechaRetiro; }
    public void setFechaRetiro(LocalDate v)  { this.fechaRetiro = v; }
    public String getMotivoRetiro()          { return motivoRetiro; }
    public void setMotivoRetiro(String v)    { this.motivoRetiro = v; }
    public String getObservacionesRetiro()   { return observacionesRetiro; }
    public void setObservacionesRetiro(String v) { this.observacionesRetiro = v; }
}
