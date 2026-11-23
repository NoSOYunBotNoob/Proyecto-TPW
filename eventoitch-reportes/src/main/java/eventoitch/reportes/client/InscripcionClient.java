package eventoitch.reportes.client;

import java.util.List;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

import eventoitch.reportes.dto.client.InscripcionClientDto;

@FeignClient(name = "${microservicios.inscripciones.nombre:eventoitchInscripciones2}",
		url = "${microservicios.inscripciones.url:}")
public interface InscripcionClient {

	@GetMapping("/api/inscripciones")
	List<InscripcionClientDto> listar(
			@RequestParam(value = "eventoId", required = false) Long eventoId,
			@RequestParam(value = "estudianteId", required = false) Long estudianteId,
			@RequestParam(value = "estado", required = false) String estado,
			@RequestParam(value = "agendaId", required = false) Long agendaId,
			@RequestParam(value = "page", required = false) Integer pagina,
			@RequestParam(value = "size", required = false) Integer tamanio);

	@GetMapping("/api/inscripciones/{id}")
	InscripcionClientDto obtener(@PathVariable("id") Long id);
}
