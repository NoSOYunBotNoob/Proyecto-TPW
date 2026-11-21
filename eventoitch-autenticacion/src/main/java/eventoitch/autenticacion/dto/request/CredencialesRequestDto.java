package eventoitch.autenticacion.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@AllArgsConstructor
@NoArgsConstructor
@Getter
@Setter
public class CredencialesRequestDto {

	@NotBlank(message = "El username es obligatorio")
	@Size(max = 100, message = "El username no puede exceder 100 caracteres")
	private String username;
	@NotBlank(message = "La contrasena actual es obligatoria")
	@Size(min = 8, max = 72,
			message = "La contrasena actual debe contener entre 8 y 72 caracteres")
	private String passwordActual;
	@Size(min = 8, max = 72,
			message = "La nueva contrasena debe contener entre 8 y 72 caracteres")
	private String passwordNueva;
}
