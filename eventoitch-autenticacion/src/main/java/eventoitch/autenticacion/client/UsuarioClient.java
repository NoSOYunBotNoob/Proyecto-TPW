package eventoitch.autenticacion.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import eventoitch.autenticacion.dto.response.UsuarioResponseDto;

@FeignClient(
		name = "eventoitch-usuarios",
		url = "${usuarios.service.url}",
		configuration = UsuarioClientConfig.class)
public interface UsuarioClient {
	
	@GetMapping("/api/usuarios/internal/{id}")
	UsuarioResponseDto buscarUsuarioPorId(@PathVariable Long id);

	@GetMapping("/api/usuarios/admin-base")
	UsuarioResponseDto buscarAdministradorBase();
	
}
