package eventoitch.reportes.service;
import eventoitch.reportes.security.Identidad;

import eventoitch.reportes.dto.request.ReporteFiltroDto;
import eventoitch.reportes.dto.response.ReporteAsistenciaResumenDto;
import eventoitch.reportes.dto.response.ReporteCategoriasDto;
import eventoitch.reportes.dto.response.ReporteEspaciosDto;
import eventoitch.reportes.dto.response.ReporteEventosDto;
import eventoitch.reportes.dto.response.ReporteInscripcionesDto;
import eventoitch.reportes.dto.response.ReporteParticipacionEstudianteDto;

public interface ReporteService {

	ReporteEventosDto generarReporteEventos(ReporteFiltroDto filtro);

	ReporteInscripcionesDto generarReporteInscripciones(ReporteFiltroDto filtro);

	ReporteAsistenciaResumenDto generarReporteAsistencia(ReporteFiltroDto filtro);

	ReporteParticipacionEstudianteDto generarParticipacionEstudiante(
			Long estudianteId, ReporteFiltroDto filtro);

	ReporteCategoriasDto generarReporteCategorias(ReporteFiltroDto filtro);

	ReporteEspaciosDto generarReporteEspacios(ReporteFiltroDto filtro);

    boolean puedeGestionarEvento(Long eventoId);
    boolean puedeConsultarAsistenciaEvento(Long eventoId);
    boolean puedeConsultarParticipacion(Long estudianteId, Long eventoId);
}
