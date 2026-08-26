package co.recuca.arranque.persistencia;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * Reflejo JPA de {@code empleados.campo_empleado}, el catálogo de metadatos de la
 * ficha (RF-EMP-14, DEC-029).
 *
 * <p>Es una tabla <b>de solo lectura para la aplicación</b>: la puebla la
 * migración V11 y ningún caso de uso la modifica. El rol {@code recuca_app} tiene
 * privilegio de escritura sobre ella como sobre casi todas, pero no hay código
 * que lo use, y esa ausencia es intencionada: cambiar qué campo es habilitable es
 * una decisión de diseño del sistema, no una operación de RRHH.</p>
 */
@Entity
@Table(name = "campo_empleado", schema = "empleados")
public class CampoEmpleadoEntidad {

    @Id
    private Long id;

    @Column(name = "codigo", nullable = false, length = 60)
    private String codigo;

    @Column(name = "nombre", nullable = false, length = 120)
    private String nombre;

    @Column(name = "grupo_anexo_d", nullable = false, length = 30)
    private String grupoAnexoD;

    @Column(name = "habilitable_por_solicitud", nullable = false)
    private boolean habilitablePorSolicitud;

    @Column(name = "es_derivado", nullable = false)
    private boolean esDerivado;

    @Column(name = "orden", nullable = false)
    private Short orden;

    public Long getId()                       { return id; }
    public String getCodigo()                 { return codigo; }
    public String getNombre()                 { return nombre; }
    public String getGrupoAnexoD()            { return grupoAnexoD; }
    public boolean isHabilitablePorSolicitud() { return habilitablePorSolicitud; }
    public boolean isEsDerivado()             { return esDerivado; }
    public Short getOrden()                   { return orden; }
}
