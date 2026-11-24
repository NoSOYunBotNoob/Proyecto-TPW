package eventoitch.reportes.client;

import java.util.List;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import eventoitch.reportes.dto.client.EventoClientDto;

@FeignClient(name = "${microservicios.eventos.nombre:eventoitch-eventos}",
		url = "${microservicios.eventos.url:}")
public interface EventoClient {

	@GetMapping("/api/evento")
	List<EventoClientDto> listar();

	@GetMapping("/api/evento/{id}")
	EventoClientDto obtener(@PathVariable("id") Long id);
}
