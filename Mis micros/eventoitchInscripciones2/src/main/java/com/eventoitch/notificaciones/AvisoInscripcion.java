package com.eventoitch.notificaciones;
import jakarta.persistence.*;
import java.time.LocalDateTime;
@Entity
@Table(name="inscripcion_avisos",uniqueConstraints=@UniqueConstraint(name="uk_inscripcion_aviso_clave",columnNames="clave"))
public class AvisoInscripcion {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) public Long id;
    @Column(nullable=false,length=160) public String clave;
    @Column(name="usuario_id",nullable=false) public Long usuarioId;
    @Column(name="evento_id",nullable=false) public Long eventoId;
    @Column(name="agenda_id") public Long agendaId;
    @Column(nullable=false,length=150) public String titulo;
    @Column(nullable=false,length=4000) public String mensaje;
    @Column(nullable=false) public boolean correo;
    @Column(nullable=false) public boolean completado;
    @Column(nullable=false) public int intentos;
    @Column(name="proximo_intento",nullable=false) public LocalDateTime proximoIntento;
    @Column(name="ultimo_error",length=500) public String ultimoError;
    @Version @Column(nullable=false) public Long version;
}
