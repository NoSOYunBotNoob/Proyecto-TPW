package eventoitch.reportes.service;

import eventoitch.reportes.dto.response.ReporteAsistenciaDto;
import eventoitch.reportes.dto.response.ReporteAsistenciaResumenDto;
import eventoitch.reportes.dto.response.ReporteCategoriasDto;
import eventoitch.reportes.dto.response.ReporteEspaciosDto;
import eventoitch.reportes.dto.response.ReporteEventosDto;
import eventoitch.reportes.dto.response.ReporteInscripcionesDto;
import eventoitch.reportes.dto.response.ReporteParticipacionEstudianteDto;

public interface ReportePdfService {

	byte[] generarReporteAsistencias(ReporteAsistenciaDto dto);

	byte[] generarPdfEventos(ReporteEventosDto reporte);

	byte[] generarPdfInscripciones(ReporteInscripcionesDto reporte);

	byte[] generarPdfAsistencia(ReporteAsistenciaResumenDto reporte);

	byte[] generarPdfParticipacion(ReporteParticipacionEstudianteDto reporte);

	byte[] generarPdfCategorias(ReporteCategoriasDto reporte);

	byte[] generarPdfEspacios(ReporteEspaciosDto reporte);

}
