package eventoitch.usuarios.dto.request;

import com.fasterxml.jackson.annotation.JsonProperty;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Null;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@AllArgsConstructor
@NoArgsConstructor
@Getter
@Setter
public class UsuarioRequestDto {

	@Null(message = "El id se genera en el servidor")
	private Long usuarioId;

	@NotBlank(message = "El nombre es obligatorio")
	@Size(max = 100, message = "El nombre no puede exceder 100 caracteres")
	private String nombre;

	@NotBlank(message = "Los apellidos son obligatorios")
	@Size(max = 150, message = "Los apellidos no pueden exceder 150 caracteres")
	private String apellidos;

	@NotBlank(message = "El correo electronico es obligatorio")
	@Email(message = "El correo electronico no tiene un formato valido")
	@Size(max = 254, message = "El correo electronico no puede exceder 254 caracteres")
	private String email;

	@Pattern(regexp = "^[0-9]{10}$", message = "El telefono debe contener exactamente 10 digitos")
	private String telefono;

	// La referencia de foto solo la genera el servidor mediante multipart.
	@JsonProperty(access = JsonProperty.Access.READ_ONLY)
	private String urlFotografia;

	@JsonProperty(access = JsonProperty.Access.READ_ONLY)
	private Boolean estatus;

	@Size(max = 40, message = "El tipo de usuario no es valido")
	private String tipoUsuario;
}
