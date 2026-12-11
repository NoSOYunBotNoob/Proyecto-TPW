
package com.eventoitch.notificaciones.model;

import java.time.LocalDateTime;

import jakarta.persistence.*;

@Entity
@Table(name = "notificaciones")
public class Notificacion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "usuario_id", nullable = false)
    private Long usuarioId;

    @Column(nullable = false, length = 150)
    private String titulo;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String mensaje;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "tipo_notificacion_id", nullable = false)
    private TipoNotificacion tipoNotificacion;

    @Column(name = "fecha_envio", nullable = false)
    private LocalDateTime fechaEnvio;

    @Column(nullable = false)
    private Boolean leido = false;

    @Column(name="clave_idempotencia",unique=true,length=180)
    public String claveIdempotencia;
    @Column(name="huella_solicitud",length=64)
    public String huellaSolicitud;
    @Column(name="evento_id") public Long eventoId;
    @Column(name="agenda_id") public Long agendaId;
    @Column(name="sesion_id") public Long sesionId;
    @Column(name="correo_estado",nullable=false,length=30)
    // Solo avisos internos; las filas antiguas conservan su estado de correo.
    public String correoEstado="DESACTIVADO";
    @Column(name="correo_destinatario",length=254)
    public String correoDestinatario;
    @Column(name="correo_intentos",nullable=false)
    public int correoIntentos;
    @Column(name="correo_proximo_intento")
    public LocalDateTime correoProximoIntento;
    @Column(name="correo_actualizado")
    public LocalDateTime correoActualizado;
    @Column(name="correo_enviado_en")
    public LocalDateTime correoEnviadoEn;
    @Column(name="correo_error",length=500)
    public String correoError;
    @Version @Column(name="version",nullable=false)
    public Long version;
    @Column(name="eliminado",nullable=false) public boolean eliminado;
    public Notificacion() {
    }

    @PrePersist
    public void antesDeGuardar() {
        if (fechaEnvio == null) {
            fechaEnvio = LocalDateTime.now(java.time.ZoneId.of("America/Mexico_City"));
        }

        if (leido == null) {
            leido = false;
        }
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getUsuarioId() {
        return usuarioId;
    }

    public void setUsuarioId(Long usuarioId) {
        this.usuarioId = usuarioId;
    }

    public String getTitulo() {
        return titulo;
    }

    public void setTitulo(String titulo) {
        this.titulo = titulo;
    }

    public String getMensaje() {
        return mensaje;
    }

    public void setMensaje(String mensaje) {
        this.mensaje = mensaje;
    }

    public TipoNotificacion getTipoNotificacion() {
        return tipoNotificacion;
    }

    public void setTipoNotificacion(TipoNotificacion tipoNotificacion) {
        this.tipoNotificacion = tipoNotificacion;
    }

    public LocalDateTime getFechaEnvio() {
        return fechaEnvio;
    }

    public void setFechaEnvio(LocalDateTime fechaEnvio) {
        this.fechaEnvio = fechaEnvio;
    }

    public Boolean getLeido() {
        return leido;
    }

    public void setLeido(Boolean leido) {
        this.leido = leido;
    }
}
