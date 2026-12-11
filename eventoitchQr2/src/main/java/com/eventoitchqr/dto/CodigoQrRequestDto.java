package com.eventoitchqr.dto;
import java.time.LocalDate;
import jakarta.validation.constraints.*;
import lombok.Data;
@Data
public class CodigoQrRequestDto {
    @Positive private Long eventoId;
    @NotNull @Positive private Long agendaId;
    @NotNull private LocalDate fechaEvento;
}
