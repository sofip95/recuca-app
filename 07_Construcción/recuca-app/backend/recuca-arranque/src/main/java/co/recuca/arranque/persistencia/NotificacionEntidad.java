package co.recuca.arranque.persistencia;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

/** Reflejo JPA de {@code notificaciones.notificacion} (CU-119, CU-120). */
@Entity
@Table(name = "notificacion", schema = "notificaciones")
public class NotificacionEntidad {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "destinatario_cuenta_id", nullable = false)
    private Long destinatarioCuentaId;

    @Column(name = "tipo", nullable = false, length = 40)
    private String tipo;

    @Column(name = "titulo", nullable = false, length = 200)
    private String titulo;

    @Column(name = "descripcion", length = 1000)
    private String descripcion;

    @Column(name = "origen_entidad_tipo", length = 60)
    private String origenEntidadTipo;

    @Column(name = "origen_entidad_id")
    private Long origenEntidadId;

    @Column(name = "estado", nullable = false, length = 10)
    private String estado;

    @Column(name = "canal", nullable = false, length = 20)
    private String canal;

    @Column(name = "emitida_en", nullable = false)
    private Instant emitidaEn;

    @Column(name = "leida_en")
    private Instant leidaEn;

    public Long getId()                              { return id; }
    public Long getDestinatarioCuentaId()             { return destinatarioCuentaId; }
    public void setDestinatarioCuentaId(Long v)       { this.destinatarioCuentaId = v; }
    public String getTipo()                           { return tipo; }
    public void setTipo(String v)                     { this.tipo = v; }
    public String getTitulo()                         { return titulo; }
    public void setTitulo(String v)                   { this.titulo = v; }
    public String getDescripcion()                    { return descripcion; }
    public void setDescripcion(String v)              { this.descripcion = v; }
    public String getOrigenEntidadTipo()              { return origenEntidadTipo; }
    public void setOrigenEntidadTipo(String v)        { this.origenEntidadTipo = v; }
    public Long getOrigenEntidadId()                  { return origenEntidadId; }
    public void setOrigenEntidadId(Long v)            { this.origenEntidadId = v; }
    public String getEstado()                         { return estado; }
    public void setEstado(String v)                   { this.estado = v; }
    public String getCanal()                          { return canal; }
    public void setCanal(String v)                    { this.canal = v; }
    public Instant getEmitidaEn()                     { return emitidaEn; }
    public void setEmitidaEn(Instant v)               { this.emitidaEn = v; }
    public Instant getLeidaEn()                       { return leidaEn; }
    public void setLeidaEn(Instant v)                 { this.leidaEn = v; }
}
