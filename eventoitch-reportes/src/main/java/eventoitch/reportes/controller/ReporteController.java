package eventoitch.reportes.controller;

import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import eventoitch.reportes.dto.request.ReporteFiltroDto;
import eventoitch.reportes.dto.response.ReporteAsistenciaResumenDto;
import eventoitch.reportes.dto.response.ReporteCategoriasDto;
import eventoitch.reportes.dto.response.ReporteEspaciosDto;
import eventoitch.reportes.dto.response.ReporteEventosDto;
import eventoitch.reportes.dto.response.ReporteInscripcionesDto;
import eventoitch.reportes.dto.response.ReporteParticipacionEstudianteDto;
import eventoitch.reportes.service.ReporteService;
import eventoitch.reportes.service.ReportePdfService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/reportes")
@RequiredArgsConstructor
@Validated
public class ReporteController {

	private final ReporteService reporteService;
	private final ReportePdfService reportePdfService;

	@GetMapping("/eventos")
	public ReporteEventosDto eventos(@Valid @ModelAttribute ReporteFiltroDto filtro) {
		return reporteService.generarReporteEventos(filtro);
	}

	@GetMapping(value = "/eventos/pdf", produces = MediaType.APPLICATION_PDF_VALUE)
	public ResponseEntity<byte[]> eventosPdf(
			@Valid @ModelAttribute ReporteFiltroDto filtro) {
		return pdf("reporte-eventos.pdf", reportePdfService.generarPdfEventos(
				reporteService.generarReporteEventos(filtro)));
	}

	@GetMapping("/inscripciones")
	public ReporteInscripcionesDto inscripciones(
			@Valid @ModelAttribute ReporteFiltroDto filtro) {
		return reporteService.generarReporteInscripciones(filtro);
	}

	@GetMapping(value = "/inscripciones/pdf", produces = MediaType.APPLICATION_PDF_VALUE)
	public ResponseEntity<byte[]> inscripcionesPdf(
			@Valid @ModelAttribute ReporteFiltroDto filtro) {
		return pdf("reporte-inscripciones.pdf", reportePdfService.generarPdfInscripciones(
				reporteService.generarReporteInscripciones(filtro)));
	}

	@GetMapping("/asistencia")
	public ReporteAsistenciaResumenDto asistencia(
			@Valid @ModelAttribute ReporteFiltroDto filtro) {
		return reporteService.generarReporteAsistencia(filtro);
	}

	@GetMapping(value = "/asistencia/pdf", produces = MediaType.APPLICATION_PDF_VALUE)
	public ResponseEntity<byte[]> asistenciaPdf(
			@Valid @ModelAttribute ReporteFiltroDto filtro) {
		return pdf("reporte-asistencia.pdf", reportePdfService.generarPdfAsistencia(
				reporteService.generarReporteAsistencia(filtro)));
	}

	@GetMapping("/estudiantes/{estudianteId}/participacion")
	public ReporteParticipacionEstudianteDto participacion(
			@PathVariable @Positive(message = "estudianteId debe ser positivo") Long estudianteId,
			@Valid @ModelAttribute ReporteFiltroDto filtro) {
		eventoitch.reportes.security.SecurityConfig.propio(estudianteId);
		return reporteService.generarParticipacionEstudiante(estudianteId, filtro);
	}

	@GetMapping(value = "/estudiantes/{estudianteId}/participacion/pdf",
			produces = MediaType.APPLICATION_PDF_VALUE)
	public ResponseEntity<byte[]> participacionPdf(
			@PathVariable @Positive(message = "estudianteId debe ser positivo") Long estudianteId,
			@Valid @ModelAttribute ReporteFiltroDto filtro) {
		eventoitch.reportes.security.SecurityConfig.propio(estudianteId);
		return pdf("reporte-participacion-estudiante-" + estudianteId + ".pdf",
				reportePdfService.generarPdfParticipacion(
					reporteService.generarParticipacionEstudiante(estudianteId, filtro)));
	}

	@GetMapping("/categorias")
	public ReporteCategoriasDto categorias(
			@Valid @ModelAttribute ReporteFiltroDto filtro) {
		return reporteService.generarReporteCategorias(filtro);
	}

	@GetMapping(value = "/categorias/pdf", produces = MediaType.APPLICATION_PDF_VALUE)
	public ResponseEntity<byte[]> categoriasPdf(
			@Valid @ModelAttribute ReporteFiltroDto filtro) {
		return pdf("reporte-categorias.pdf", reportePdfService.generarPdfCategorias(
				reporteService.generarReporteCategorias(filtro)));
	}

	@GetMapping("/espacios")
	public ReporteEspaciosDto espacios(@Valid @ModelAttribute ReporteFiltroDto filtro) {
		return reporteService.generarReporteEspacios(filtro);
	}

	@GetMapping(value = "/espacios/pdf", produces = MediaType.APPLICATION_PDF_VALUE)
	public ResponseEntity<byte[]> espaciosPdf(
			@Valid @ModelAttribute ReporteFiltroDto filtro) {
		return pdf("reporte-espacios.pdf", reportePdfService.generarPdfEspacios(
				reporteService.generarReporteEspacios(filtro)));
	}

	private ResponseEntity<byte[]> pdf(String nombre, byte[] contenido) {
		return ResponseEntity.ok().contentType(MediaType.APPLICATION_PDF)
				.header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.inline()
						.filename(nombre).build().toString())
				.contentLength(contenido.length).body(contenido);
	}
}
