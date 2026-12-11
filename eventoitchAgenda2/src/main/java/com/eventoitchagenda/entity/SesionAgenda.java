package com.eventoitchagenda.entity;
import java.time.*;
import jakarta.persistence.*;
import lombok.*;
@Entity
@Table(name="agenda_sesiones", uniqueConstraints = @UniqueConstraint(name="uk_agenda_dia_original", columnNames = {"agenda_id","fecha_original"}),
indexes = @Index(name="idx_sesion_ocupacion", columnList="espacio_id,fecha,hora_inicio,hora_fin"))
@Getter @Setter @NoArgsConstructor
public class SesionAgenda {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @Version @Column(name="revision", nullable = false) private Long revision;
    @Column(name="consulta_clima_id") private Long consultaClimaId;
    @Column(name="agenda_id", nullable = false) private Long agendaId;
    @Column(name="evento_id", nullable = false) private Long eventoId;
    @Column(name="espacio_id", nullable = false) private Long espacioId;
    @Column(name="fecha_original", nullable = false) private LocalDate fechaOriginal;
    @Column(nullable = false) private LocalDate fecha;
    @Column(name="hora_inicio", nullable = false) private LocalTime horaInicio;
    @Column(name="hora_fin", nullable = false) private LocalTime horaFin;
    @Enumerated(EnumType.STRING) @Column(name="estado_disponibilidad", nullable = false, length = 30) private EstadoDisponibilidad estadoDisponibilidad;
    @Column(nullable = false) private boolean modificada;
    @Column(nullable = false) private boolean eliminado;
}
