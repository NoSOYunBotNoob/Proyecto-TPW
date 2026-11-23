package eventoitch.reportes.dto.client;

import java.time.LocalDateTime;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record InscripcionClientDto(
		Long id,
		Long eventoId,
		Long agendaId,
		Long estudianteId,
		LocalDateTime fechaInscripcion,
		String estado,
		Long posicionEspera,
		Boolean eliminado,
		LocalDateTime fechaEliminacion) {
}
