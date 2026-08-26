package co.recuca.arranque.persistencia;

import jakarta.persistence.*;
import org.hibernate.annotations.JdbcType;

/** Reflejo JPA de {@code empleados.elemento_catalogo}. */
@Entity
@Table(name = "elemento_catalogo", schema = "empleados")
public class ElementoCatalogoEntidad {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "catalogo_parametrico_id", nullable = false)
    private Long catalogoParametricoId;

    /**
     * {@code citext}: con texto libre sensible a mayúsculas, «Afro»,
     * «afrodescendiente» y «Negro» serían tres etnias distintas y ningún gráfico
     * del perfil sociodemográfico podría construirse (INV-CAT-01, RF-HOJ-02).
     */
    @JdbcType(TipoCitext.class)
    @Column(name = "nombre", nullable = false, columnDefinition = "citext")
    private String nombre;

    @Column(name = "orden", nullable = false)
    private Short orden;

    @Column(name = "es_valor_oficial", nullable = false)
    private boolean esValorOficial;

    @Column(name = "estado", nullable = false, length = 15)
    private String estado;

    public Long getId()                        { return id; }
    public void setId(Long v)                  { this.id = v; }
    public Long getCatalogoParametricoId()     { return catalogoParametricoId; }
    public void setCatalogoParametricoId(Long v) { this.catalogoParametricoId = v; }
    public String getNombre()                  { return nombre; }
    public void setNombre(String v)            { this.nombre = v; }
    public Short getOrden()                    { return orden; }
    public void setOrden(Short v)              { this.orden = v; }
    public boolean isEsValorOficial()          { return esValorOficial; }
    public void setEsValorOficial(boolean v)   { this.esValorOficial = v; }
    public String getEstado()                  { return estado; }
    public void setEstado(String v)            { this.estado = v; }
}
