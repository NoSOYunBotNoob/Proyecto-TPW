package eventoitch.autenticacion.dto.response;

import java.time.LocalDateTime;
import java.util.List;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@AllArgsConstructor
@NoArgsConstructor
@Getter
@Setter
public class AutenticacionResponseDto {
	
	private Long id;
	private Long usuarioId;
	private String username;
	private LocalDateTime ultimoAcceso;
	private List<String> roles;
	
}
