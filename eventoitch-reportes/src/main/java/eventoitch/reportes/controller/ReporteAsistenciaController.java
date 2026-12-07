package eventoitch.reportes.controller;

import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import eventoitch.reportes.service.ReporteAsistenciaService;
import lombok.AllArgsConstructor;

@RestController
@RequestMapping("/api/reportes/asistencias")
@AllArgsConstructor
public class ReporteAsistenciaController {

	private ReporteAsistenciaService reporteAsistenciaService;

	@GetMapping(value = "/evento/{idEvento}/pdf",
			produces = MediaType.APPLICATION_PDF_VALUE)
	public ResponseEntity<byte[]> generarReportePorEvento(
			@PathVariable Long idEvento) {
		byte[] pdf = reporteAsistenciaService.generarReportePorEvento(idEvento);
		String nombreArchivo = "reporte-asistencias-evento-" + idEvento + ".pdf";
		return ResponseEntity.ok()
				.contentType(MediaType.APPLICATION_PDF)
				.header(
						HttpHeaders.CONTENT_DISPOSITION,
						ContentDisposition.inline()
								.filename(nombreArchivo)
								.build()
								.toString())
				.contentLength(pdf.length)
				.body(pdf);
	}

}
