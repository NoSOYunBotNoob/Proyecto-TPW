package eventoitch.autenticacion.dto.response;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@com.fasterxml.jackson.annotation.JsonIgnoreProperties(ignoreUnknown = true)
@AllArgsConstructor
@NoArgsConstructor
@Getter
@Setter
public class UsuarioResponseDto {
	
	private Long usuarioId;
	private String nombre;
	private String apellidos;
	private String email;
	private String telefono;
	private Boolean estatus;
	private String tipoUsuario;
	
}
