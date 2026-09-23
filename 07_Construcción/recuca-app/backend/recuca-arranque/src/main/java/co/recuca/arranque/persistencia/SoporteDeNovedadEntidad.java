package co.recuca.arranque.persistencia;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;

/** Reflejo JPA de {@code novedades.soporte_novedad} (RF-AUS-04, CU-043). */
@Entity
@Table(name = "soporte_novedad", schema = "novedades")
public class SoporteDeNovedadEntidad {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "novedad_ausentismo_id", nullable = false)
    private Long novedadAusentismoId;

    @Column(name = "numero", nullable = false)
    private Short numero;

    @Column(name = "archivo_ruta", nullable = false, length = 512)
    private String archivoRuta;

    @Column(name = "archivo_nombre_original", nullable = false, length = 255)
    private String archivoNombreOriginal;

    @Column(name = "archivo_formato", nullable = false, length = 6)
    private String archivoFormato;

    @Column(name = "archivo_tamano_bytes", nullable = false)
    private Long archivoTamanoBytes;

    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "archivo_hash", nullable = false, length = 64)
    private String archivoHash;

    @Column(name = "fecha_carga", nullable = false)
    private Instant fechaCarga;

    @Column(name = "cargado_por")
    private Long cargadoPor;

    @Column(name = "vigente", nullable = false)
    private boolean vigente;

    public Long getId()                                  { return id; }
    public Long getNovedadAusentismoId()                 { return novedadAusentismoId; }
    public void setNovedadAusentismoId(Long v)            { this.novedadAusentismoId = v; }
    public Short getNumero()                              { return numero; }
    public void setNumero(Short v)                        { this.numero = v; }
    public String getArchivoRuta()                        { return archivoRuta; }
    public void setArchivoRuta(String v)                  { this.archivoRuta = v; }
    public String getArchivoNombreOriginal()              { return archivoNombreOriginal; }
    public void setArchivoNombreOriginal(String v)        { this.archivoNombreOriginal = v; }
    public String getArchivoFormato()                     { return archivoFormato; }
    public void setArchivoFormato(String v)               { this.archivoFormato = v; }
    public Long getArchivoTamanoBytes()                   { return archivoTamanoBytes; }
    public void setArchivoTamanoBytes(Long v)             { this.archivoTamanoBytes = v; }
    public String getArchivoHash()                        { return archivoHash; }
    public void setArchivoHash(String v)                  { this.archivoHash = v; }
    public Instant getFechaCarga()                        { return fechaCarga; }
    public void setFechaCarga(Instant v)                  { this.fechaCarga = v; }
    public Long getCargadoPor()                           { return cargadoPor; }
    public void setCargadoPor(Long v)                     { this.cargadoPor = v; }
    public boolean isVigente()                            { return vigente; }
    public void setVigente(boolean v)                     { this.vigente = v; }
}
