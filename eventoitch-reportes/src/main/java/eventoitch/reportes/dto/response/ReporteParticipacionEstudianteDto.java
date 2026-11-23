package eventoitch.reportes.dto.response;

import java.time.LocalDateTime;
import java.util.List;

public record ReporteParticipacionEstudianteDto(
		LocalDateTime generadoEn,
		FiltrosAplicadosDto filtros,
		Long estudianteId,
		String estudiante,
		Resumen resumen,
		List<EventoParticipacion> eventos) {

	public record Resumen(long eventosInscritos, long eventosAsistidos,
			long inasistencias, double porcentajeParticipacion) { }

	public record EventoParticipacion(Long eventoId, String evento,
			String estadoInscripcion, LocalDateTime fechaInscripcion,
			boolean asistio, long registrosAsistencia) { }
}
