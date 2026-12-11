package com.eventoitch.entity;

import java.time.LocalDateTime;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Entity
@Table(name = "solicitudes_participacion", uniqueConstraints = @UniqueConstraint(
        name = "uk_solicitud_agenda_participante", columnNames = {"agenda_id", "solicitante_id"}),
        indexes = @Index(name = "idx_solicitud_evento_estado", columnList = "evento_id,estado"))
@Getter
@Setter
public class SolicitudParticipacion {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @Version private Long version;
    @Column(name = "solicitante_id", nullable = false) private Long solicitanteId;
    @Column(name = "evento_id", nullable = false) private Long eventoId;
    @Column(name = "agenda_id", nullable = false) private Long agendaId;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 20)
    private EstadoSolicitudParticipacion estado;
    @Column(name = "fecha_solicitud", nullable = false) private LocalDateTime fechaSolicitud;
    @Column(name = "fecha_resolucion") private LocalDateTime fechaResolucion;
    @Column(name = "responsable_id") private Long responsableId;
    @Column(length = 500) private String motivo;
    @Column(name = "inscripcion_id", unique = true) private Long inscripcionId;
}
