package com.eventoitchagenda.entity;

import jakarta.persistence.*;
import lombok.*;

/** Confirmacion durable del estado de Eventos, creada en la transaccion de Agenda. */
@Entity
@Table(name="agenda_estados_evento_pendientes", indexes={
    @Index(name="idx_estado_evento_pendiente",columnList="completada,id"),
    @Index(name="idx_estado_evento_orden",columnList="evento_id,completada,id")
})
@Getter @Setter @NoArgsConstructor
public class SolicitudEstadoEvento {
    @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
    @Column(name="evento_id",nullable=false) private Long eventoId;
    @Column(nullable=false,length=30) private String estado;
    @Column(name="espacio_id") private Long espacioId;
    @Column(name="espacio_anterior_id") private Long espacioAnteriorId;
    @Column(nullable=false) private boolean completada;
    @Column(nullable=false) private int intentos;
    @Column(name="ultimo_error",length=200) private String ultimoError;

    public SolicitudEstadoEvento(Long eventoId,String estado) {
        this.eventoId=eventoId;
        this.estado=estado;
    }

    public SolicitudEstadoEvento(Long eventoId,Long espacioId,Long espacioAnteriorId) {
        this(eventoId,"CAMBIO_UBICACION");
        this.espacioId=espacioId;
        this.espacioAnteriorId=espacioAnteriorId;
    }
}
