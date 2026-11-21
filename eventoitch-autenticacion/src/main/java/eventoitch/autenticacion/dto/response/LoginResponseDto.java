package eventoitch.autenticacion.dto.response;

import java.time.Instant;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@AllArgsConstructor
@NoArgsConstructor
@Getter
@Setter
public class LoginResponseDto {
	
	private String token;
	private String tipo;
	private Instant expiraEn;
private Long usuarioId;
private java.util.List<String> roles;
	
}


