
package com.eventoitch.clima.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public class ConsultaClimaRequest {

    @NotNull(message = "El ID del evento es obligatorio")
    @Positive(message = "El ID del evento debe ser mayor a cero")
    private Long eventoId;

    @NotBlank(message = "La ciudad es obligatoria")
    private String ciudad;

    public ConsultaClimaRequest() {
    }

    public Long getEventoId() {
        return eventoId;
    }

    public void setEventoId(Long eventoId) {
        this.eventoId = eventoId;
    }

    public String getCiudad() {
        return ciudad;
    }

    public void setCiudad(String ciudad) {
        this.ciudad = ciudad;
    }
}
