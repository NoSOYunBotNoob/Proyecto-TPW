package eventoitch.reportes.client;

import java.util.List;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import eventoitch.reportes.dto.client.AsistenciaClientDto;

@FeignClient(name = "${microservicios.asistencia.nombre:asistencia}",
		url = "${microservicios.asistencia.url:}")
public interface AsistenciaClient {

	@GetMapping("/api/asistencia")
	List<AsistenciaClientDto> listar();

	@GetMapping("/api/asistencia/evento/{eventoId}")
	List<AsistenciaClientDto> listarPorEvento(
			@PathVariable("eventoId") Long eventoId);

	@GetMapping("/api/asistencia/evento/{eventoId}/estudiante/{estudianteId}")
	List<AsistenciaClientDto> listarPorEventoYEstudiante(
			@PathVariable("eventoId") Long eventoId,
			@PathVariable("estudianteId") Long estudianteId);
}
