package eventoitch.reportes.dto.response;

import java.time.LocalDateTime;
import java.util.List;

public record ReporteEspaciosDto(
		LocalDateTime generadoEn,
		FiltrosAplicadosDto filtros,
		List<PorEspacio> espacios) {

	public record PorEspacio(Long espacioId, String espacio, String tipo,
			Integer capacidad, long eventos, long sesiones,
			long capacidadDisponible, long asistencias,
			Double porcentajeUtilizacion, long sesionesProgramadas, long sesionesPendientes,
            long personasUnicas, long registrosPorRevisar, boolean capacidadConocida) { }
}
