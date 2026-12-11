package eventoitch.autenticacion.dto.response;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@JsonIgnoreProperties(ignoreUnknown = true)
@AllArgsConstructor
@NoArgsConstructor
@Getter
@Setter
public class RegistroUsuarioInternoResponseDto {

	private Long usuarioId;
	private String nombre;
	private String apellidos;
	private String email;
	private String telefono;
	private Boolean estatus;
	private String tipoUsuario;
	private String numeroControl;
	private String rfc;
}
