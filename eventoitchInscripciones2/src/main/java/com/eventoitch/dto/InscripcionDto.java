package com.eventoitch.dto;
import java.time.LocalDateTime;
import com.eventoitch.entity.EstadoInscripcion;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.*;
import lombok.Data;
@Data
public class InscripcionDto {
    @Null(message = "El id se genera en el servidor") private Long id;
    @Positive private Long eventoId;
    @Positive private Long agendaId;
    @NotNull @Positive private Long estudianteId;
    @JsonProperty(access = JsonProperty.Access.READ_ONLY) private String estudianteNombre;
    @Null(message = "La fecha se genera en el servidor") private LocalDateTime fechaInscripcion;
    private EstadoInscripcion estado;
    @Null(message = "La posicion se calcula en el servidor") private Long posicionEspera;
    @Null(message = "El borrado se administra mediante DELETE") private Boolean eliminado;
    @Null(message = "La fecha se genera en el servidor") private LocalDateTime fechaEliminacion;
}

