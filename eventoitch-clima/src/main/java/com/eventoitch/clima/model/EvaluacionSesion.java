package com.eventoitch.clima.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name="evaluaciones_sesion",uniqueConstraints=@UniqueConstraint(name="uk_evaluacion_clave",columnNames="clave"))
public class EvaluacionSesion {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY)
    public Long id;
    @Column(nullable=false,length=160) public String clave;
    @Column(nullable=false,length=64) public String huella;
    @Column(nullable=false) public Long eventoId;
    @Column(nullable=false) public Long sesionId;
    @Column(nullable=false) public Long revision;
    @Column(nullable=false) public LocalDateTime inicio;
    @Column(nullable=false) public LocalDateTime fin;
    @Column(nullable=false) public String zonaHoraria;
    @Column(nullable=false) public boolean riesgo;
    @Column(nullable=false) public double probabilidadMaxima;
    @Column(nullable=false) public double vientoMaximo;
    @Column(nullable=false) public LocalDateTime evaluadaEn;
    @Column(nullable=false) public LocalDateTime validaHasta;
    @Column(nullable=false,length=500) public String motivo;
}
