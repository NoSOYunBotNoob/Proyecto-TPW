package eventoitch.reportes.dto.client;

import java.time.LocalDate;
import java.time.LocalDateTime;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

@JsonIgnoreProperties(ignoreUnknown = true)
public record AsistenciaClientDto(
		Long id,
		Long idInscripcion,
		Long idEvento,
		Long idEstudiante,
		LocalDate fechaAsistencia,
		LocalDateTime fechaHoraEntrada,
		String metodoValidacion,
		Boolean asistio,
		Integer estatus,
		Long sesionId,
		LocalDateTime fechaRegistro) {
}
