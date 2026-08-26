package co.recuca.arranque.persistencia;

import jakarta.persistence.*;

import java.time.Instant;

@Entity
@Table(name = "contrasena_anterior", schema = "seguridad")
public class ContrasenaAnteriorEntidad {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "cuenta_acceso_id", nullable = false)
    private Long cuentaAccesoId;

    @Column(name = "contrasena_hash", nullable = false)
    private String contrasenaHash;

    @Column(name = "sustituida_en", nullable = false)
    private Instant sustituidaEn;

    protected ContrasenaAnteriorEntidad() { }

    public Long getId() { return id; }
    public Long getCuentaAccesoId() { return cuentaAccesoId; }
    public void setCuentaAccesoId(Long v) { this.cuentaAccesoId = v; }
    public String getContrasenaHash() { return contrasenaHash; }
    public void setContrasenaHash(String v) { this.contrasenaHash = v; }
    public Instant getSustituidaEn() { return sustituidaEn; }
    public void setSustituidaEn(Instant v) { this.sustituidaEn = v; }
}
