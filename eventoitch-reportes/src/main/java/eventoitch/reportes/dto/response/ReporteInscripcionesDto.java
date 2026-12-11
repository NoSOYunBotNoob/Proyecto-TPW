package eventoitch.reportes.dto.response;

import java.time.LocalDateTime;
import java.util.List;

public record ReporteInscripcionesDto(
		LocalDateTime generadoEn,
		FiltrosAplicadosDto filtros,
		Resumen resumen,
		List<PorEvento> eventos) {

	public record Resumen(long total, long activas, long canceladas,
			long enListaEspera, long personasUnicas, long plazasOfertadas, long inscripcionesSinAgenda,
            long confirmadasSinOferta, java.util.Map<String,Long> personasPorPerfil) { }

	public record PorEvento(Long eventoId, String evento, Integer cupoMaximo,
			long inscripciones, long activas, long canceladas,
			long enListaEspera, Double porcentajeOcupacion, long personasUnicas, long plazasOfertadas,
            long confirmadasSinOferta, List<PorAgenda> agendas) { }

    public record PorAgenda(Long agendaId, Integer cupoAplicable, boolean ofertada, long activas,
            long canceladas, long enListaEspera, Double porcentajeOcupacion) {}
}
