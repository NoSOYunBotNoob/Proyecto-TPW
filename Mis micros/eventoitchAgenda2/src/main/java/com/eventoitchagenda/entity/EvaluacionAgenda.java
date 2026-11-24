package com.eventoitchagenda.entity;
import jakarta.persistence.*;
import java.time.LocalDateTime;
@Entity
@Table(name="agenda_evaluaciones_clima",uniqueConstraints=@UniqueConstraint(name="uk_agenda_evaluacion_clave",columnNames="clave"))
public class EvaluacionAgenda {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) public Long id;
    @Column(nullable=false,length=160) public String clave;
    @Column(name="sesion_id",nullable=false) public Long sesionId;
    @Column(name="revision_sesion",nullable=false) public Long revisionSesion;
    @Column(nullable=false,length=30) public String estado="PENDIENTE";
    @Column(name="consulta_clima_id") public Long consultaClimaId;
    @Column(nullable=false) public int intentos;
    @Column(name="ultimo_error",length=500) public String ultimoError;
    @Column(name="proximo_intento",nullable=false) public LocalDateTime proximoIntento;
    @Version @Column(nullable=false) public Long version=0L;
}
