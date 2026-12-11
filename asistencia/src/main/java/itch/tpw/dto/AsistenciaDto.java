package itch.tpw.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;
import itch.tpw.entity.MetodoValidacion;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class AsistenciaDto {
    private Long id;
    private Long idInscripcion;
    private Long idEvento;
    private Long idEstudiante;
    private LocalDate fechaAsistencia;
    private LocalDateTime fechaHoraEntrada;
    @com.fasterxml.jackson.annotation.JsonProperty(access = com.fasterxml.jackson.annotation.JsonProperty.Access.READ_ONLY)
    private LocalDateTime fechaRegistro;
    @com.fasterxml.jackson.annotation.JsonProperty(access = com.fasterxml.jackson.annotation.JsonProperty.Access.READ_ONLY)
    private Long registradoPor;
    private MetodoValidacion metodoValidacion;
    private Boolean asistio;
    private Integer estatus;
    private Long sesionId;
    private Boolean registradaAhora;
    private String motivoCorreccion;

    public AsistenciaDto(Long id, Long idInscripcion, Long idEvento, Long idEstudiante,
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
