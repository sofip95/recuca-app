package co.recuca.arranque.persistencia;

import jakarta.persistence.*;
import org.hibernate.annotations.ColumnTransformer;
import org.hibernate.annotations.JdbcType;
import org.hibernate.annotations.JdbcTypeCode;
import java.sql.Types;

import java.time.Instant;

@Entity
@Table(name = "sesion", schema = "seguridad")
public class SesionEntidad {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "cuenta_acceso_id", nullable = false)
    private Long cuentaAccesoId;

    /**
     * La columna es {@code char(64)}: el hexadecimal de un SHA-256 mide siempre
     * exactamente 64 caracteres, de modo que el tipo fijo documenta esa
     * invariante y evita el relleno con espacios que {@code char} produciría con
     * un valor más corto. PostgreSQL lo reporta como {@code bpchar}, no como
     * {@code varchar}, y la validación de esquema lo compara literalmente.
     */
    @JdbcTypeCode(Types.CHAR)
    @Column(name = "token_hash", nullable = false, length = 64)
    private String tokenHash;

    @Column(nullable = false)
    private String tipo;

    @Column(name = "iniciada_en", nullable = false)
    private Instant iniciadaEn;

    @Column(name = "ultima_actividad_en", nullable = false)
    private Instant ultimaActividadEn;

    @Column(name = "expira_en", nullable = false)
    private Instant expiraEn;

    /**
     * La columna es {@code inet}. Se mapea como texto porque Hibernate no trae un
     * tipo propio y la aplicación nunca hace aritmética de redes sobre ella; el
     * tipo se conserva en la base porque valida la dirección al insertarla, que
     * es justo lo que evita que una cabecera manipulada meta basura en la bitácora.
     */
    @JdbcType(TipoCitext.class)
    @ColumnTransformer(write = "?::inet")
    @Column(name = "direccion_origen", columnDefinition = "inet")
    private String direccionOrigen;

    protected SesionEntidad() { }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getCuentaAccesoId() { return cuentaAccesoId; }
    public void setCuentaAccesoId(Long v) { this.cuentaAccesoId = v; }
    public String getTokenHash() { return tokenHash; }
    public void setTokenHash(String v) { this.tokenHash = v; }
    public String getTipo() { return tipo; }
    public void setTipo(String v) { this.tipo = v; }
    public Instant getIniciadaEn() { return iniciadaEn; }
    public void setIniciadaEn(Instant v) { this.iniciadaEn = v; }
    public Instant getUltimaActividadEn() { return ultimaActividadEn; }
    public void setUltimaActividadEn(Instant v) { this.ultimaActividadEn = v; }
    public Instant getExpiraEn() { return expiraEn; }
    public void setExpiraEn(Instant v) { this.expiraEn = v; }
    public String getDireccionOrigen() { return direccionOrigen; }
    public void setDireccionOrigen(String v) { this.direccionOrigen = v; }
}
