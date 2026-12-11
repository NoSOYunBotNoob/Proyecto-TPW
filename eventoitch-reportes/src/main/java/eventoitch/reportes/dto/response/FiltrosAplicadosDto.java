package eventoitch.reportes.dto.response;

import java.time.LocalDate;

import eventoitch.reportes.dto.request.ReporteFiltroDto;

public record FiltrosAplicadosDto(
		LocalDate fechaInicio,
		LocalDate fechaFin,
		Long eventoId,
		Long categoriaId,
		Long espacioId,
		String estadoEvento,
		String estadoInscripcion, String criterioFecha, String zonaHoraria) {

	public static FiltrosAplicadosDto desde(ReporteFiltroDto filtro) {
		return new FiltrosAplicadosDto(filtro.getFechaInicio(), filtro.getFechaFin(),
				filtro.getEventoId(), filtro.getCategoriaId(), filtro.getEspacioId(),
				filtro.getEstadoEvento(), filtro.getEstadoInscripcion(), "FECHA_SESION", "America/Mexico_City");
	}
}
