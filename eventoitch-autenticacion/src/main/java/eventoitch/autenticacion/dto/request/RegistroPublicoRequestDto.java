package eventoitch.autenticacion.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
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
public class RegistroPublicoRequestDto {

	@NotBlank(message = "El tipo de usuario es obligatorio")
	private String tipoUsuario;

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

	@Pattern(regexp = "^$|^[0-9]{10}$", message = "El telefono debe contener exactamente 10 digitos")
	private String telefono;

	@Pattern(regexp = "^$|^[0-9]{8}$", message = "El numero de control debe contener exactamente 8 digitos")
	private String numeroControl;

	@Pattern(regexp = "^$|^[A-Za-z0-9]{13}$", message = "El RFC debe contener 13 caracteres alfanumericos")
	private String rfc;

	@NotBlank(message = "El username es obligatorio")
	@Size(max = 100, message = "El username no puede exceder 100 caracteres")
	private String username;

	@NotBlank(message = "La contrasena es obligatoria")
	@Size(min = 8, max = 72, message = "La contrasena debe contener entre 8 y 72 caracteres")
	private String password;

	private Boolean solicitaOrganizador = false;

	@Override
	public String toString() {
		return "RegistroPublicoRequestDto[credenciales ocultas]";
	}
}
