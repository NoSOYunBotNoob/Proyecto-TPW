package com.eventoitchagenda.dto;
import java.time.*;
import com.eventoitchagenda.entity.EstadoDisponibilidad;
public record SesionAgendaDto(Long id,Long agendaId,Long eventoId,Long espacioId,LocalDate fechaOriginal,LocalDate fecha,
        LocalTime horaInicio,LocalTime horaFin,EstadoDisponibilidad estadoDisponibilidad,boolean modificada,Long revision) {
    public SesionAgendaDto(Long id,Long agendaId,Long eventoId,Long espacioId,LocalDate fechaOriginal,LocalDate fecha,
            LocalTime horaInicio,LocalTime horaFin,EstadoDisponibilidad estadoDisponibilidad,boolean modificada) {
        this(id,agendaId,eventoId,espacioId,fechaOriginal,fecha,horaInicio,horaFin,estadoDisponibilidad,modificada,null);
    }
}
