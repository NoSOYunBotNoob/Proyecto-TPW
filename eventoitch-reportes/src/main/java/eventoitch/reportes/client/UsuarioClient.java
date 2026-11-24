package eventoitch.reportes.client;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import eventoitch.reportes.dto.client.UsuarioClientDto;

@FeignClient(name = "${microservicios.usuarios.nombre:eventoitch-usuarios}",
		url = "${microservicios.usuarios.url:}")
public interface UsuarioClient {

	@GetMapping("/api/usuarios/internal/{id}")
	UsuarioClientDto obtenerInterno(@PathVariable("id") Long id);
}
