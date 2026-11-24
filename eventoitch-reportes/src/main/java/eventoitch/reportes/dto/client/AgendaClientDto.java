package eventoitch.reportes.dto.client;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record AgendaClientDto(
		Long id,
		Long eventoId,
		Long espacioId,
		LocalDate fechaInicio,
		LocalDate fechaFin,
		LocalDate fechaInicioEfectiva,
		LocalDate fechaFinEfectiva,
		LocalTime horaInicio,
		LocalTime horaFin,
		String estadoDisponibilidad,
		Boolean publicada,
		LocalDateTime inscripcionInicio,
		LocalDateTime inscripcionFin,
		Boolean eliminado,
		List<SesionAgendaClientDto> sesiones) {
}
