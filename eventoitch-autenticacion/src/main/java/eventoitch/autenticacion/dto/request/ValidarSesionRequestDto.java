package eventoitch.autenticacion.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ValidarSesionRequestDto(@NotBlank @Size(max = 16384) String token) {
    @Override
    public String toString() {
        return "ValidarSesionRequestDto[token=oculto]";
    }
}
