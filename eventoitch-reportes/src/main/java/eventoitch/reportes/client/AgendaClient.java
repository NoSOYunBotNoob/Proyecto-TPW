package eventoitch.reportes.client;

import java.time.LocalDate;
import java.util.List;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

import eventoitch.reportes.dto.client.AgendaClientDto;
import eventoitch.reportes.dto.client.SesionAgendaClientDto;

@FeignClient(name = "${microservicios.agenda.nombre:eventoitchAgenda2}",
		url = "${microservicios.agenda.url:}")
public interface AgendaClient {

	@GetMapping("/api/agenda")
	List<AgendaClientDto> listar(
			@RequestParam(value = "eventoId", required = false) Long eventoId,
			@RequestParam(value = "espacioId", required = false) Long espacioId,
			@RequestParam(value = "fechaInicio", required = false)
			@DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaInicio,
			@RequestParam(value = "fechaFin", required = false)
			@DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaFin,
			@RequestParam(value = "page", required = false) Integer pagina,
			@RequestParam(value = "size", required = false) Integer tamanio);

	@GetMapping("/api/agenda/{id}")
	AgendaClientDto obtener(@PathVariable("id") Long id);

	@GetMapping("/api/agenda/{id}/sesiones")
	List<SesionAgendaClientDto> listarSesiones(@PathVariable("id") Long id);
}
