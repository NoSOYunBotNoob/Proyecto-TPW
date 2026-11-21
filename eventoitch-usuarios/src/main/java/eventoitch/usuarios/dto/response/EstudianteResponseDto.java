package eventoitch.usuarios.dto.response;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@AllArgsConstructor
@NoArgsConstructor
@Getter
@Setter
public class EstudianteResponseDto {
	
	private String numeroControl;
	private UsuarioResponseDto usuario;

}
