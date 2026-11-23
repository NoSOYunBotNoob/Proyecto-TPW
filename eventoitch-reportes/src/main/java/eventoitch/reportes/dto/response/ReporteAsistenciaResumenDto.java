package eventoitch.reportes.dto.response;

import java.time.LocalDateTime;
import java.util.List;

public record ReporteAsistenciaResumenDto(
		LocalDateTime generadoEn,
		FiltrosAplicadosDto filtros,
		Resumen resumen,
		List<PorEvento> eventos) {

	public record Resumen(long inscritosConfirmados, long asistentes,
			long ausentes, double porcentajeAsistencia,
			long validacionesQr, long validacionesManuales) { }

	public record PorEvento(Long eventoId, String evento,
			long inscritosConfirmados, long asistentes, long ausentes,
			double porcentajeAsistencia, long validacionesQr,
			long validacionesManuales) { }
}
