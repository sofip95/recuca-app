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
import org.hibernate.annotations.JdbcType;

import java.util.LinkedHashSet;
import java.util.Set;

/**
 * Reflejo JPA de {@code documental.tipo_documento} (CU-020).
 *
 * <p>Clase distinta del agregado {@code TipoDocumento}, por la misma razón que
 * en M02: el agregado no tiene constructor sin argumentos ni mutadores sueltos.</p>
 *
 * <p>Los formatos y los cargos van como {@code @ElementCollection}, igual que
 * {@code solicitud_campo} en {@code SolicitudHabilitacionEntidad}: son tablas de
 * colección puras, sin atributo propio ni vida fuera de su tipo de documento.</p>
 */
@Entity
@Table(name = "tipo_documento", schema = "documental")
public class TipoDocumentoEntidad {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** {@code citext}: mismo motivo que {@code CargoEntidad.nombre} (CU-020 FE-01, DEC-018). */
    @JdbcType(TipoCitext.class)
    @Column(name = "nombre", nullable = false, columnDefinition = "citext")
    private String nombre;

    @Column(name = "obligatoriedad", nullable = false, length = 25)
    private String obligatoriedad;

    @Column(name = "estado", nullable = false, length = 15)
    private String estado;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "tipo_documento_formato", schema = "documental",
            joinColumns = @JoinColumn(name = "tipo_documento_id"))
    @Column(name = "formato", nullable = false)
    private Set<String> formatos = new LinkedHashSet<>();

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "tipo_documento_cargo", schema = "documental",
            joinColumns = @JoinColumn(name = "tipo_documento_id"))
    @Column(name = "cargo_id", nullable = false)
    private Set<Long> cargosQueExigen = new LinkedHashSet<>();

    public Long getId()                        { return id; }
    public String getNombre()                  { return nombre; }
    public void setNombre(String v)             { this.nombre = v; }
    public String getObligatoriedad()          { return obligatoriedad; }
    public void setObligatoriedad(String v)     { this.obligatoriedad = v; }
    public String getEstado()                  { return estado; }
    public void setEstado(String v)             { this.estado = v; }
    public Set<String> getFormatos()           { return formatos; }
    public void setFormatos(Set<String> v)      { this.formatos = v; }
    public Set<Long> getCargosQueExigen()      { return cargosQueExigen; }
    public void setCargosQueExigen(Set<Long> v) { this.cargosQueExigen = v; }
}
