package com.eventoitch.entity;

import jakarta.persistence.*;
import lombok.*;

/** Cerrojo persistente por evento y ultima capacidad obtenida del evento. */
@Entity
@Table(name = "inscripcion_cupos_evento")
@Getter @Setter @NoArgsConstructor
public class CupoEvento {
    @Id @Column(name = "evento_id") private Long eventoId;
    private Integer capacidad;
}

