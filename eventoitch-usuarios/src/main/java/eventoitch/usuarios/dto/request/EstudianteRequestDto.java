package eventoitch.usuarios.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@AllArgsConstructor
@NoArgsConstructor
@Getter
@Setter
public class EstudianteRequestDto {
	
	@NotBlank(message = "El numero de control es obligatorio")
	@Pattern(regexp = "^[0-9]{8}$", message = "El numero de control debe contener exactamente 8 digitos")
	private String numeroControl;
	@Valid
	@NotNull(message = "Los datos del usuario son obligatorios")
	private UsuarioRequestDto usuario;

}
