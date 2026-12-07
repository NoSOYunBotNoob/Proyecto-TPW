package com.eventoitchagenda.dto;

import java.time.LocalDate;
import java.time.LocalTime;

public record DisponibilidadDto(Long espacioId, LocalDate fecha, LocalTime horaInicio,
                                LocalTime horaFin, boolean disponible) {}
