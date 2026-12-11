package eventoitch.reportes.dto.response;

import java.time.LocalDateTime;
import java.util.List;

public record ReporteParticipacionEstudianteDto(
		LocalDateTime generadoEn,
		FiltrosAplicadosDto filtros,
		Long estudianteId,
		String estudiante,
		String tipoParticipante,
		Resumen resumen,
		List<EventoParticipacion> eventos) {

	public record Resumen(long eventosInscritos, long eventosAsistidos,
			long inasistencias, Double porcentajeParticipacion, MetricasSesionesDto sesiones) { }

	public record EventoParticipacion(Long eventoId, String evento,
			String estadoInscripcion, LocalDateTime fechaInscripcion,
			boolean asistio, long registrosAsistencia, MetricasSesionesDto sesiones) { }
}
