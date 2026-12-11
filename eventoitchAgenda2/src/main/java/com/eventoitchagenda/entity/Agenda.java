package com.eventoitchagenda.entity;
import java.time.*;
import jakarta.persistence.*;
import lombok.*;
@Entity
@Table(name="agenda", indexes = { @Index(name="idx_agenda_evento", columnList="evento_id"), @Index(name="idx_agenda_rango", columnList="espacio_id,fecha_inicio,fecha_fin") })
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Agenda {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @Column(name="evento_id", nullable = false) private Long eventoId;
    @Column(name="espacio_id", nullable = false) private Long espacioId;
    @Column(name="fecha_inicio", nullable = false) private LocalDate fechaInicio;
    @Column(name="fecha_fin", nullable = false) private LocalDate fechaFin;
    @Column(name="hora_inicio", nullable = false) private LocalTime horaInicio;
    @Column(name="hora_fin", nullable = false) private LocalTime horaFin;
    @Enumerated(EnumType.STRING) @Column(name="estado_disponibilidad", nullable = false, length = 30) private EstadoDisponibilidad estadoDisponibilidad;
    @Column(nullable = false) @Builder.Default private Boolean eliminado = false;
    @Column(name="fecha_eliminacion") private LocalDateTime fechaEliminacion;
    @Column(nullable = false) @Builder.Default private boolean publicada = false;
    @Column(name="inscripcion_inicio") private LocalDateTime inscripcionInicio;
    @Column(name="inscripcion_fin") private LocalDateTime inscripcionFin;
    @PrePersist @PreUpdate void preparar() {
        if (eliminado == null)eliminado = false;
    }
}
