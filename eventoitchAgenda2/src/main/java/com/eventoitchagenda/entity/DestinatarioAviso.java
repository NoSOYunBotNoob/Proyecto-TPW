package com.eventoitchagenda.entity;
import jakarta.persistence.*;
@Entity
@Table(name="agenda_aviso_destinatarios",uniqueConstraints=@UniqueConstraint(
    name="uk_aviso_usuario",columnNames={"aviso_id","usuario_id"}))
public class DestinatarioAviso {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) public Long id;
    @Column(name="aviso_id",nullable=false) public Long avisoId;
    @Column(name="usuario_id",nullable=false) public Long usuarioId;
    @Column(nullable=false) public boolean entregado;
    @Column(name="notificacion_id") public Long notificacionId;
}
