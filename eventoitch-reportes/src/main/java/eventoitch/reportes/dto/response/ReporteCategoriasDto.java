package eventoitch.reportes.dto.response;

import java.time.LocalDateTime;
import java.util.List;

public record ReporteCategoriasDto(
		LocalDateTime generadoEn,
		FiltrosAplicadosDto filtros,
		List<PorCategoria> categorias) {

	public record PorCategoria(Long categoriaId, String categoria,
			long eventos, long inscripciones, long asistentes,
			Double porcentajeAsistencia, long personasConfirmadas, MetricasSesionesDto sesiones) { }
}
