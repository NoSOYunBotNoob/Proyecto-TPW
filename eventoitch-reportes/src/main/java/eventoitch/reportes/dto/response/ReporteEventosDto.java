package eventoitch.reportes.dto.response;

import java.time.LocalDateTime;
import java.util.List;

public record ReporteEventosDto(
		LocalDateTime generadoEn,
		FiltrosAplicadosDto filtros,
		Resumen resumen,
		List<PorCategoria> eventosPorCategoria,
		List<Detalle> eventos) {

	public record Resumen(long total, long programados, long finalizados,
			long cancelados, long enRiesgo, double porcentajeCancelacion) { }

	public record PorCategoria(Long categoriaId, String categoria, long eventos) { }

	public record Detalle(Long eventoId, String titulo, String estado,
			Long categoriaId, String categoria, Integer cupoMaximo) { }
}
