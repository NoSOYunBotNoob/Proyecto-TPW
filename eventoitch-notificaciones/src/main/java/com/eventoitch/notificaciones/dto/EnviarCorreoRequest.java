
package com.eventoitch.notificaciones.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public class EnviarCorreoRequest {

    @NotBlank(message = "El correo destinatario es obligatorio")
    @Email(message = "El correo electrónico no es válido")
    private String correoDestinatario;

    public EnviarCorreoRequest() {
    }

    public String getCorreoDestinatario() {
        return correoDestinatario;
    }

    public void setCorreoDestinatario(String correoDestinatario) {
        this.correoDestinatario = correoDestinatario;
    }
}
