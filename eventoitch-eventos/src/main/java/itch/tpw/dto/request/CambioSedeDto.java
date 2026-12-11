package itch.tpw.dto.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

/** Confirmacion de una reserva previamente trasladada por Agenda. */
public record CambioSedeDto(@NotNull @Positive Long espacioId,
        @NotNull @Positive Long espacioAnteriorId) {}
