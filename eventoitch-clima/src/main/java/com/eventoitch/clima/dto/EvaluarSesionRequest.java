package com.eventoitch.clima.dto;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

public record EvaluarSesionRequest(
    @NotBlank @Size(max=160) String clave,
    @NotNull @Positive Long eventoId,
    @NotNull @Positive Long sesionId,
    @NotNull @PositiveOrZero Long revision,
    @NotNull LocalDateTime inicio,
    @NotNull LocalDateTime fin,
    @NotBlank String zonaHoraria,
    @NotNull @DecimalMin("-90") @DecimalMax("90") BigDecimal latitud,
    @NotNull @DecimalMin("-180") @DecimalMax("180") BigDecimal longitud) {}
