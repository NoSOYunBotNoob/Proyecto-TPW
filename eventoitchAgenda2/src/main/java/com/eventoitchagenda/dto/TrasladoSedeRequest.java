package com.eventoitchagenda.dto;

import jakarta.validation.constraints.*;

public record TrasladoSedeRequest(@NotNull @Positive Long espacioId,
        @NotBlank @Size(max=500) String motivo) {}
