package com.eventoitchagenda.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

/** Proyeccion interna de programacion publicada, sin historial ni personas. */
public record ProgramacionPublicableDto(Long id, Long eventoId, Long espacioId, String estado,
        LocalDateTime inscripcionInicio, LocalDateTime inscripcionFin, List<Sesion> sesiones) {
    public record Sesion(Long id, Long espacioId, LocalDate fecha, LocalTime horaInicio,
            LocalTime horaFin, String estado) {}
}
