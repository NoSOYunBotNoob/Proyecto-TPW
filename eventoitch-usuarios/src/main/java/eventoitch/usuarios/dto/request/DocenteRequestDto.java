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
public class DocenteRequestDto {

	@NotBlank(message = "El RFC es obligatorio")
	@Pattern(regexp = "^[A-Za-z0-9]{13}$", message = "El RFC debe contener 13 caracteres alfanumericos")
	private String rfc;

	@Valid
	@NotNull(message = "Los datos del usuario son obligatorios")
	private UsuarioRequestDto usuario;
}
