package com.eventoitchagenda.dto;

import java.time.*;
import com.eventoitchagenda.entity.EstadoDisponibilidad;
import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;

@Data
public class AgendaFiltroDto {
    private Long eventoId;
    private Long espacioId;
    @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) private LocalDate fecha;
    @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) private LocalDate fechaInicio;
    @DateTimeFormat(iso=DateTimeFormat.ISO.DATE) private LocalDate fechaFin;
    @DateTimeFormat(iso=DateTimeFormat.ISO.TIME) private LocalTime hora;
    @DateTimeFormat(iso=DateTimeFormat.ISO.TIME) private LocalTime horaInicio;
    @DateTimeFormat(iso=DateTimeFormat.ISO.TIME) private LocalTime horaFin;
    private String nombreEvento;
    private String nombreEspacio;
    private Boolean publicada;
    private Boolean inscripcionAbierta;
    private EstadoDisponibilidad estadoDisponibilidad;
    private EstadoDisponibilidad estadoSesion;
    private Integer page;
    private Integer size;
}

