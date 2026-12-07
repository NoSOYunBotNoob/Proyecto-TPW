
package com.eventoitch.clima.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

// Compatibilidad: una ciudad enviada por clientes antiguos no selecciona otra ubicacion.
@JsonIgnoreProperties({"ciudad"})
public class ConsultaClimaRequest {

    @NotNull(message = "El ID del evento es obligatorio")
    @Positive(message = "El ID del evento debe ser mayor a cero")
    private Long eventoId;

    public ConsultaClimaRequest() {
    }

    public Long getEventoId() {
        return eventoId;
    }

    public void setEventoId(Long eventoId) {
        this.eventoId = eventoId;
    }

}
