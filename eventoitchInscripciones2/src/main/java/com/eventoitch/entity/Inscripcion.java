package com.eventoitch.entity;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(
        name = "inscripciones",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_inscripcion_agenda_estudiante",
                columnNames = { "agenda_id", "estudiante_id" }
        ),
        indexes = {
                @Index(name = "idx_inscripcion_evento", columnList = "evento_id"),
                @Index(name = "idx_inscripcion_estudiante", columnList = "estudiante_id"),
                @Index(name = "idx_inscripcion_estado", columnList = "estado"),
                @Index(name = "idx_inscripcion_eliminado", columnList = "eliminado")
        }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Inscripcion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /*
     * #Pendiente (propuesta a modificar)
     * ID del evento administrado por el microservicio Eventos.
     * Confirmar el tipo definitivo y el endpoint de validacion.
     */
    @Column(name = "evento_id", nullable = false)
    private Long eventoId;

    @Column(name = "agenda_id")
    private Long agendaId;

    /*
     * #Pendiente (propuesta a modificar)
     * ID del estudiante administrado por el microservicio Usuarios.
     * Confirmar el tipo definitivo y la validacion del rol ESTUDIANTE.
     */
    @Column(name = "estudiante_id", nullable = false)
    private Long estudianteId;

    @Column(name = "fecha_inscripcion", nullable = false, updatable = false)
    private LocalDateTime fechaInscripcion;

    /** Instante de entrada a la cola actual; null para filas anteriores a esta version. */
    @Column(name = "fecha_entrada_espera")
    private LocalDateTime fechaEntradaEspera;

    @Enumerated(EnumType.STRING)
    @Column(name = "estado", nullable = false, length = 30)
    private EstadoInscripcion estado;

    @Column(name = "eliminado", nullable = false)
    @Builder.Default
    private Boolean eliminado = false;

    @Column(name = "espera_manual", nullable = false)
    @Builder.Default
    private boolean esperaManual = false;

    @Column(name = "fecha_eliminacion")
    private LocalDateTime fechaEliminacion;

    @PrePersist
    protected void prePersist() {
        if (fechaInscripcion == null) {
            fechaInscripcion = LocalDateTime.now();
        }

        if (eliminado == null) {
            eliminado = false;
        }
    }
}

