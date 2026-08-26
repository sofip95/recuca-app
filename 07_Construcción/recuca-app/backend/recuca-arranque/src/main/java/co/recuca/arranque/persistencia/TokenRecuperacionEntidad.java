package co.recuca.arranque.persistencia;

import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;

import java.sql.Types;
import java.time.Instant;

@Entity
@Table(name = "token_recuperacion", schema = "seguridad")
public class TokenRecuperacionEntidad {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "cuenta_acceso_id", nullable = false)
    private Long cuentaAccesoId;

    @JdbcTypeCode(Types.CHAR)
    @Column(name = "token_hash", nullable = false, length = 64)
    private String tokenHash;

    @Column(name = "emitido_en", nullable = false)
    private Instant emitidoEn;

    @Column(name = "expira_en", nullable = false)
    private Instant expiraEn;

    @Column(nullable = false)
    private boolean usado;

    protected TokenRecuperacionEntidad() { }

    public Long getId() { return id; }
    public Long getCuentaAccesoId() { return cuentaAccesoId; }
    public void setCuentaAccesoId(Long v) { this.cuentaAccesoId = v; }
    public String getTokenHash() { return tokenHash; }
    public void setTokenHash(String v) { this.tokenHash = v; }
    public Instant getEmitidoEn() { return emitidoEn; }
    public void setEmitidoEn(Instant v) { this.emitidoEn = v; }
    public Instant getExpiraEn() { return expiraEn; }
    public void setExpiraEn(Instant v) { this.expiraEn = v; }
    public boolean isUsado() { return usado; }
    public void setUsado(boolean v) { this.usado = v; }
}
