package eventoitch.autenticacion.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RolDescripcionRequestDto(
        @NotBlank @Size(max = 255) String descripcion) {}
