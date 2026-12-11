package com.eventoitchagenda.dto;
import java.time.*;
import java.util.List;
import com.eventoitchagenda.entity.EstadoDisponibilidad;
import com.fasterxml.jackson.annotation.*;
import jakarta.validation.constraints.*;
import lombok.Data;
@Data
public class AgendaDto {
    @Null private Long id;
    @NotNull @Positive private Long eventoId;
    /** Dato de salida y compatibilidad: en escritura se ignora y se obtiene desde Eventos. */
    private Long espacioId;
    private LocalDate fechaInicio;
    private LocalDate fechaFin;
    @Null private LocalDate fechaInicioEfectiva;
    @Null private LocalDate fechaFinEfectiva;
    /** Entrada antigua equivalente a un rango de un dia. */
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY) private LocalDate fecha;
    @NotNull private LocalTime horaInicio;
    @NotNull private LocalTime horaFin;
    private EstadoDisponibilidad estadoDisponibilidad;
    private Boolean publicada;
    private LocalDateTime inscripcionInicio;
    private LocalDateTime inscripcionFin;
    @Null private Boolean eliminado;
    @Null private LocalDateTime fechaEliminacion;
    @Null private List<SesionAgendaDto> sesiones;
    public LocalDate getFechaInicio() { return fechaInicio == null?fecha:fechaInicio; }
    public LocalDate getFechaFin() { return fechaFin == null?fecha:fechaFin; }
    @JsonIgnore @AssertTrue(message="fechaInicio y fechaFin son obligatorias y fechaFin no puede ser anterior")
    public boolean isFechasValidas() { return getFechaInicio() != null && getFechaFin() != null && !getFechaFin().isBefore(getFechaInicio()); }
    @JsonIgnore @AssertTrue(message="horaFin debe ser posterior a horaInicio")
    public boolean isHorarioValido() { return horaInicio == null || horaFin == null || horaFin.isAfter(horaInicio); }
    @JsonIgnore @AssertTrue(message="Las horas no admiten fracciones de segundo")
    public boolean isPrecisionValida() { return(horaInicio == null || horaInicio.getNano() == 0) && (horaFin == null || horaFin.getNano() == 0); }
    @JsonIgnore @AssertTrue(message="No mezcle fecha antigua con fechaInicio/fechaFin")
    public boolean isFormatoFechaValido() { return fecha == null || (fechaInicio == null && fechaFin == null); }
}
