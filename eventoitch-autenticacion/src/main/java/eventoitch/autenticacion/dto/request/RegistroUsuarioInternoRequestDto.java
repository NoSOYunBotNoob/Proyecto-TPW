package eventoitch.autenticacion.dto.request;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@AllArgsConstructor
@NoArgsConstructor
@Getter
@Setter
public class RegistroUsuarioInternoRequestDto {

	private String tipoUsuario;
	private String nombre;
	private String apellidos;
	private String email;
	private String telefono;
	private String numeroControl;
	private String rfc;
}
