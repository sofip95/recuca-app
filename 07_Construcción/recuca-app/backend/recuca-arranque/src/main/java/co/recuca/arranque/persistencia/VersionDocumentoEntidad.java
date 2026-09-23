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

/**
 * Reflejo JPA de {@code documental.version_documento} (RF-DOC-06, CU-021).
 *
 * <p><b>El privilegio es angosto a propósito (V12):</b> {@code recuca_app}
 * tiene {@code UPDATE} revocado sobre esta tabla salvo la columna
 * {@code vigente} —el historial no destructivo no se modifica una vez
 * escrito—. Por eso {@code VersionDocumentoJpa} marca una versión como no
 * vigente con una consulta {@code @Modifying} dirigida solo a esa columna
 * ({@code marcarNoVigente}), nunca guardando una entidad completa releída y
 * mutada: {@code save()} sobre esta entidad tras cambiar cualquier otro campo
 * fallaría contra el privilegio real, y solo lo revelaría una prueba
 * conectada como {@code recuca_app} (DEC-133).</p>
 */
@Entity
@Table(name = "version_documento", schema = "documental")
public class VersionDocumentoEntidad {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "documento_empleado_id", nullable = false)
    private Long documentoEmpleadoId;

    @Column(name = "numero", nullable = false)
    private Short numero;

    @Column(name = "archivo_ruta", nullable = false, length = 512)
    private String archivoRuta;

    @Column(name = "archivo_nombre_original", nullable = false, length = 255)
    private String archivoNombreOriginal;

    @Column(name = "archivo_formato", nullable = false, length = 6)
    private String archivoFormato;

    @Column(name = "archivo_tamano_bytes", nullable = false)
    private long archivoTamanoBytes;

    /** {@code char(64)}, no {@code varchar}: el tipo Java {@code String} por sí
     * solo mapea a VARCHAR y la validación de esquema de Hibernate rechazaría
     * la columna real (mismo choque que resuelve {@code TipoCitext} para
     * {@code citext}, aquí con el código de tipo estándar de JDBC). */
    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "archivo_hash", nullable = false, length = 64)
    private String archivoHash;

    @Column(name = "fecha_carga", nullable = false)
    private Instant fechaCarga;

    @Column(name = "cargado_por")
    private Long cargadoPor;

    @Column(name = "origen", nullable = false, length = 30)
    private String origen;

    @Column(name = "solicitud_habilitacion_id")
    private Long solicitudHabilitacionId;

    @Column(name = "vigente", nullable = false)
    private boolean vigente;

    public Long getId()                            { return id; }
    public Long getDocumentoEmpleadoId()           { return documentoEmpleadoId; }
    public void setDocumentoEmpleadoId(Long v)     { this.documentoEmpleadoId = v; }
    public Short getNumero()                        { return numero; }
    public void setNumero(Short v)                  { this.numero = v; }
    public String getArchivoRuta()                 { return archivoRuta; }
    public void setArchivoRuta(String v)           { this.archivoRuta = v; }
    public String getArchivoNombreOriginal()       { return archivoNombreOriginal; }
    public void setArchivoNombreOriginal(String v) { this.archivoNombreOriginal = v; }
    public String getArchivoFormato()              { return archivoFormato; }
    public void setArchivoFormato(String v)        { this.archivoFormato = v; }
    public long getArchivoTamanoBytes()            { return archivoTamanoBytes; }
    public void setArchivoTamanoBytes(long v)      { this.archivoTamanoBytes = v; }
    public String getArchivoHash()                 { return archivoHash; }
    public void setArchivoHash(String v)           { this.archivoHash = v; }
    public Instant getFechaCarga()                 { return fechaCarga; }
    public void setFechaCarga(Instant v)           { this.fechaCarga = v; }
    public Long getCargadoPor()                    { return cargadoPor; }
    public void setCargadoPor(Long v)              { this.cargadoPor = v; }
    public String getOrigen()                       { return origen; }
    public void setOrigen(String v)                { this.origen = v; }
    public Long getSolicitudHabilitacionId()       { return solicitudHabilitacionId; }
    public void setSolicitudHabilitacionId(Long v) { this.solicitudHabilitacionId = v; }
    public boolean isVigente()                      { return vigente; }
    public void setVigente(boolean v)              { this.vigente = v; }
}
