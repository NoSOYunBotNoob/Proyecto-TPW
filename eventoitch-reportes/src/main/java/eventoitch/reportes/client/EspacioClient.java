package eventoitch.reportes.client;

import java.util.List;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import eventoitch.reportes.dto.client.EspacioClientDto;

@FeignClient(name="eventoitch-espacios")
public interface EspacioClient {

	@GetMapping("/api/espacio")
	List<EspacioClientDto> listar();

	@GetMapping("/api/espacio/{id}")
	EspacioClientDto obtener(@PathVariable("id") Long id);
}
