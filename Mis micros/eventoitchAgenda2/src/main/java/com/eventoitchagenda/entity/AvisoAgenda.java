package com.eventoitchagenda.entity;
import jakarta.persistence.*;
import java.time.LocalDateTime;
@Entity
@Table(name="agenda_avisos",uniqueConstraints=@UniqueConstraint(name="uk_aviso_clave",columnNames="clave"))
public class AvisoAgenda {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) public Long id;
    @Column(nullable=false,length=160) public String clave;
    @Column(name="agenda_id",nullable=false) public Long agendaId;
    @Column(name="evento_id",nullable=false) public Long eventoId;
    @Column(name="sesion_id",nullable=false) public Long sesionId;
    @Column(nullable=false,length=150) public String titulo;
    @Column(nullable=false,length=4000) public String mensaje;
    @Column(name="tipo_codigo",nullable=false,length=30) public String tipoCodigo;
    @Column(nullable=false) public boolean correo;
    @Column(name="audiencia_resuelta",nullable=false) public boolean audienciaResuelta;
    @Column(nullable=false) public boolean completado;
    @Column(nullable=false) public int intentos;
    @Column(name="proximo_intento",nullable=false) public LocalDateTime proximoIntento;
    @Column(name="ultimo_error",length=500) public String ultimoError;
    @Version @Column(nullable=false) public Long version=0L;
}
