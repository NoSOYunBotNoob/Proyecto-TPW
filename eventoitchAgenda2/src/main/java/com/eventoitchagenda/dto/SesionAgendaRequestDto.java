package com.eventoitchagenda.dto;
import java.time.*;
import com.eventoitchagenda.entity.EstadoDisponibilidad;
import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.validation.constraints.*;
public record SesionAgendaRequestDto(@NotNull LocalDate fecha, @NotNull LocalTime horaInicio, @NotNull LocalTime horaFin,
    EstadoDisponibilidad estadoDisponibilidad, @PositiveOrZero Long revisionEsperada,
@Size(max = 500) String motivo, @Positive Long consultaClimaId) {
    public SesionAgendaRequestDto(LocalDate fecha, LocalTime horaInicio, LocalTime horaFin, EstadoDisponibilidad estadoDisponibilidad) {
        this(fecha, horaInicio, horaFin, estadoDisponibilidad, null, null, null);
    }
    @JsonIgnore @AssertTrue(message="Horario invalido: fin posterior al inicio y sin fracciones")
    public boolean isHorarioValido() { return horaInicio == null || horaFin == null || (horaFin.isAfter(horaInicio) && horaInicio.getNano() == 0 && horaFin.getNano() == 0); }
}
