package itch.tpw.entity;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "asistencia", uniqueConstraints = @UniqueConstraint(
    name = "uk_asistencia_sesion_estudiante",
    columnNames = {"sesion_id", "idEstudiante"}))
public class Asistencia {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name="sesion_id")
    private Long sesionId;

    @jakarta.persistence.Version
    private Long version = 0L;

    @Column(name = "idInscripcion")
    private Long idInscripcion;

    @Column(name = "idEvento")
    private Long idEvento;

    @Column(name = "idEstudiante")
    private Long idEstudiante;

    @Column(name = "fechaAsistencia")
    private LocalDate fechaAsistencia;

    @Column(name = "fechaHoraEntrada")
    private LocalDateTime fechaHoraEntrada;

    // Momento de captura, distinto de una hora de entrada efectivamente conocida.
    @Column(name = "fecha_registro")
    private LocalDateTime fechaRegistro;

    @Column(name = "registrado_por")
    private Long registradoPor;

    @Enumerated(EnumType.STRING)
    @Column(name = "metodoValidacion")
    private MetodoValidacion metodoValidacion;

    @Column(name = "asistio")
    private Boolean asistio;

    // 1 = activo, 0 = eliminado logicamente (no se borra de la base de datos)
    @Column(name = "estatus")
    private Integer estatus;

    public Asistencia(Long id, Long idInscripcion, Long idEvento, Long idEstudiante,
            LocalDate fechaAsistencia, LocalDateTime fechaHoraEntrada, MetodoValidacion metodoValidacion,
            Boolean asistio, Integer estatus) {
        this.id=id;
        this.idInscripcion=idInscripcion;
        this.idEvento=idEvento;
        this.idEstudiante=idEstudiante;
        this.fechaAsistencia=fechaAsistencia;
        this.fechaHoraEntrada=fechaHoraEntrada;
        this.metodoValidacion=metodoValidacion;
        this.asistio=asistio;
        this.estatus=estatus;
    }
}
