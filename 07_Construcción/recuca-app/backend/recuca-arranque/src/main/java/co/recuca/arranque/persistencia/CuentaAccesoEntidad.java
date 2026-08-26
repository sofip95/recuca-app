package co.recuca.arranque.persistencia;

import jakarta.persistence.*;
import org.hibernate.annotations.JdbcType;

import java.time.Instant;

/**
 * Reflejo JPA de {@code seguridad.cuenta_acceso}.
 *
 * <p>Es una clase distinta del agregado {@code CuentaAcceso} a propósito. Anotar
 * el agregado con JPA obligaría a darle constructor sin argumentos y campos
 * mutables por reflexión, es decir, a abrir justo los huecos que el agregado
 * cierra para sostener sus invariantes. El precio es este mapeo explícito, que
 * es trabajo mecánico y localizado.</p>
 */
@Entity
@Table(name = "cuenta_acceso", schema = "seguridad")
public class CuentaAccesoEntidad {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "empleado_id")
    private Long empleadoId;

    /**
     * La columna es {@code citext}, un tipo propio de PostgreSQL que compara sin
     * distinguir mayúsculas. El controlador JDBC lo reporta como
     * {@code Types.OTHER}, de modo que la validación de esquema de Hibernate
     * rechazaría el mapeo por defecto a {@code varchar}. {@link TipoCitext}
     * concilia las dos cosas: declara OTHER y enlaza como texto.
     */
    @JdbcType(TipoCitext.class)
    @Column(name = "identificador_acceso", nullable = false, columnDefinition = "citext")
    private String identificadorAcceso;

    @Column(name = "contrasena_hash", nullable = false)
    private String contrasenaHash;

    @Column(nullable = false)
    private String rol;

    @Column(name = "tipo_cuenta", nullable = false)
    private String tipoCuenta;

    @Column(nullable = false)
    private String estado;

    @Column(name = "cambio_obligatorio_pendiente", nullable = false)
    private boolean cambioObligatorioPendiente;

    @Column(name = "credencial_inicial_emitida_en")
    private Instant credencialInicialEmitidaEn;

    @Column(name = "credencial_inicial_caduca_el")
    private Instant credencialInicialCaducaEl;

    @Column(name = "intentos_fallidos", nullable = false)
    private short intentosFallidos;

    @Column(name = "bloqueada_hasta")
    private Instant bloqueadaHasta;

    @Column(name = "primer_ingreso_en")
    private Instant primerIngresoEn;

    protected CuentaAccesoEntidad() { }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getEmpleadoId() { return empleadoId; }
    public void setEmpleadoId(Long empleadoId) { this.empleadoId = empleadoId; }
    public String getIdentificadorAcceso() { return identificadorAcceso; }
    public void setIdentificadorAcceso(String v) { this.identificadorAcceso = v; }
    public String getContrasenaHash() { return contrasenaHash; }
    public void setContrasenaHash(String v) { this.contrasenaHash = v; }
    public String getRol() { return rol; }
    public void setRol(String v) { this.rol = v; }
    public String getTipoCuenta() { return tipoCuenta; }
    public void setTipoCuenta(String v) { this.tipoCuenta = v; }
    public String getEstado() { return estado; }
    public void setEstado(String v) { this.estado = v; }
    public boolean isCambioObligatorioPendiente() { return cambioObligatorioPendiente; }
    public void setCambioObligatorioPendiente(boolean v) { this.cambioObligatorioPendiente = v; }
    public Instant getCredencialInicialEmitidaEn() { return credencialInicialEmitidaEn; }
    public void setCredencialInicialEmitidaEn(Instant v) { this.credencialInicialEmitidaEn = v; }
    public Instant getCredencialInicialCaducaEl() { return credencialInicialCaducaEl; }
    public void setCredencialInicialCaducaEl(Instant v) { this.credencialInicialCaducaEl = v; }
    public short getIntentosFallidos() { return intentosFallidos; }
    public void setIntentosFallidos(short v) { this.intentosFallidos = v; }
    public Instant getBloqueadaHasta() { return bloqueadaHasta; }
    public void setBloqueadaHasta(Instant v) { this.bloqueadaHasta = v; }
    public Instant getPrimerIngresoEn() { return primerIngresoEn; }
    public void setPrimerIngresoEn(Instant v) { this.primerIngresoEn = v; }
}
