package eventoitch.autenticacion.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@AllArgsConstructor
@NoArgsConstructor
@Getter
@Setter
public class AutenticacionRequestDto {
    private Boolean solicitaOrganizador = false;
	//id se genera automaticamente
	@Positive(message = "El id de la autenticacion no es valido")
	private Long id;
	@NotNull(message = "El id del usuario es obligatorio")
	@Positive(message = "El id del usuario no es valido")
	private Long usuarioId;
	@NotBlank(message = "El username es obligatorio")
	@Size(max = 100, message = "El username no puede exceder 100 caracteres")
	private String username;
	@NotBlank(message = "La contrasena es obligatoria")
	@Size(min = 8, max = 72, message = "La contrasena debe contener entre 8 y 72 caracteres")
	private String password;
	
}
