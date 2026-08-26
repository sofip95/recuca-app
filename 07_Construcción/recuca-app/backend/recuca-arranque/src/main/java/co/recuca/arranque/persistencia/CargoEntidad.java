package co.recuca.arranque.persistencia;

import jakarta.persistence.*;
import org.hibernate.annotations.JdbcType;

/**
 * Reflejo JPA de {@code empleados.cargo}.
 *
 * <p>Clase distinta del agregado {@code Cargo}, por la misma razón que en M01:
 * anotar el agregado obligaría a darle constructor sin argumentos y campos
 * mutables por reflexión, abriendo justo los huecos que cierra para sostener sus
 * invariantes.</p>
 */
@Entity
@Table(name = "cargo", schema = "empleados")
public class CargoEntidad {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /**
     * {@code citext}: sin unicidad insensible a mayúsculas, «Mesero» y «mesero»
     * serían cargos distintos y la obligatoriedad documental condicionada al
     * cargo fallaría en silencio (CU-131 FE-01, RN-10, DEC-018).
     */
    @JdbcType(TipoCitext.class)
    @Column(name = "nombre", nullable = false, columnDefinition = "citext")
    private String nombre;

    @Column(name = "area_dependencia", nullable = false, length = 120)
    private String areaDependencia;

    @Column(name = "estado", nullable = false, length = 15)
    private String estado;

    public Long getId()                  { return id; }
    public void setId(Long id)           { this.id = id; }
    public String getNombre()            { return nombre; }
    public void setNombre(String v)      { this.nombre = v; }
    public String getAreaDependencia()   { return areaDependencia; }
    public void setAreaDependencia(String v) { this.areaDependencia = v; }
    public String getEstado()            { return estado; }
    public void setEstado(String v)      { this.estado = v; }
}
