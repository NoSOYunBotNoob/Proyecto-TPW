package eventoitch.reportes.dto.response;

import java.time.LocalDateTime;
import java.util.List;

public record ReporteInscripcionesDto(
		LocalDateTime generadoEn,
		FiltrosAplicadosDto filtros,
		Resumen resumen,
		List<PorEvento> eventos) {

	public record Resumen(long total, long activas, long canceladas,
			long enListaEspera) { }

	public record PorEvento(Long eventoId, String evento, Integer cupoMaximo,
			long inscripciones, long activas, long canceladas,
			long enListaEspera, double porcentajeOcupacion) { }
}
