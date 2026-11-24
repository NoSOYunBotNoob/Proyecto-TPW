package eventoitch.reportes.dto.client;

import java.time.LocalDate;
import java.time.LocalTime;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record SesionAgendaClientDto(
		Long id,
		Long agendaId,
		Long eventoId,
		Long espacioId,
		LocalDate fechaOriginal,
		LocalDate fecha,
		LocalTime horaInicio,
		LocalTime horaFin,
		String estadoDisponibilidad,
		Boolean modificada,
		Long revision) {
}
