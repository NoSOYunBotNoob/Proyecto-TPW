package eventoitch.autenticacion.dto.response;

import java.util.List;

import eventoitch.autenticacion.entity.EstadoSolicitudOrganizador;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@AllArgsConstructor
@NoArgsConstructor
@Getter
@Setter
public class RegistroPublicoResponseDto {

	private Long id;
	private Long usuarioId;
	private String username;
	private String nombre;
	private String apellidos;
	private String email;
	private String telefono;
	private String tipoUsuario;
	private String numeroControl;
	private String rfc;
	private Boolean aprobada;
	private EstadoSolicitudOrganizador solicitudOrganizador;
	private List<String> roles;
	private String mensaje;
}
