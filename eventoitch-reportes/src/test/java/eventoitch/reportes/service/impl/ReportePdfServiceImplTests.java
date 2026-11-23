package eventoitch.reportes.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.Test;

import eventoitch.reportes.dto.response.AsistenciaReporteDto;
import eventoitch.reportes.dto.response.FiltrosAplicadosDto;
import eventoitch.reportes.dto.response.ReporteAsistenciaResumenDto;
import eventoitch.reportes.dto.response.ReporteAsistenciaDto;
import eventoitch.reportes.dto.response.ReporteCategoriasDto;
import eventoitch.reportes.dto.response.ReporteEspaciosDto;
import eventoitch.reportes.dto.response.ReporteEventosDto;
import eventoitch.reportes.dto.response.ReporteInscripcionesDto;
import eventoitch.reportes.dto.response.ReporteParticipacionEstudianteDto;

class ReportePdfServiceImplTests {

	private final ReportePdfServiceImpl pdfService =
			new ReportePdfServiceImpl();

	@Test
	void generaPdfConAsistenciasEnriquecidas() {
		AsistenciaReporteDto asistencia = new AsistenciaReporteDto(
				1L,
				"Ana Lopez",
				"INSCRITO",
				LocalDateTime.of(2026, 10, 20, 10, 30),
				LocalDate.of(2026, 10, 29),
				LocalDateTime.of(2026, 10, 29, 8, 56),
				true,
				"QR",
				1);
		ReporteAsistenciaDto reporte = new ReporteAsistenciaDto(
				1L,
				"Conferencia de prueba",
				List.of(asistencia));

		byte[] pdf = pdfService.generarReporteAsistencias(reporte);

		assertTrue(pdf.length > 500);
		assertEquals(
				"%PDF-",
				new String(pdf, 0, 5, StandardCharsets.US_ASCII));
	}

	@Test
	void generaPdfCuandoNoHayAsistencias() {
		ReporteAsistenciaDto reporte = new ReporteAsistenciaDto(
				1L,
				"Evento sin asistencias",
				List.of());

		byte[] pdf = pdfService.generarReporteAsistencias(reporte);

		assertTrue(pdf.length > 500);
	}

	@Test
	void generaLosSeisReportesConGraficas() {
		FiltrosAplicadosDto filtros = new FiltrosAplicadosDto(null, null,
				null, null, null, null, null);
		LocalDateTime ahora = LocalDateTime.of(2026, 11, 23, 10, 0);

		assertPdf("eventos", pdfService.generarPdfEventos(new ReporteEventosDto(ahora, filtros,
				new ReporteEventosDto.Resumen(3, 1, 1, 1, 0, 33.33),
				List.of(new ReporteEventosDto.PorCategoria(1L, "Academica", 3)),
				List.of(new ReporteEventosDto.Detalle(1L, "Conferencia", "FINALIZADO",
						1L, "Academica", 100)))));

		assertPdf("inscripciones", pdfService.generarPdfInscripciones(new ReporteInscripcionesDto(ahora,
				filtros, new ReporteInscripcionesDto.Resumen(10, 8, 1, 1),
				List.of(new ReporteInscripcionesDto.PorEvento(1L, "Conferencia", 100,
						10, 8, 1, 1, 8.0)))));

		assertPdf("asistencia", pdfService.generarPdfAsistencia(new ReporteAsistenciaResumenDto(ahora,
				filtros, new ReporteAsistenciaResumenDto.Resumen(8, 6, 2, 75, 4, 2),
				List.of(new ReporteAsistenciaResumenDto.PorEvento(1L, "Conferencia",
						8, 6, 2, 75, 4, 2)))));

		assertPdf("participacion", pdfService.generarPdfParticipacion(new ReporteParticipacionEstudianteDto(
				ahora, filtros, 10L, "Ana Lopez",
				new ReporteParticipacionEstudianteDto.Resumen(2, 1, 1, 50),
				List.of(new ReporteParticipacionEstudianteDto.EventoParticipacion(1L,
						"Conferencia", "INSCRITO", ahora.minusDays(2), true, 1)))));

		assertPdf("categorias", pdfService.generarPdfCategorias(new ReporteCategoriasDto(ahora, filtros,
				List.of(new ReporteCategoriasDto.PorCategoria(1L, "Academica",
						3, 20, 15, 75)))));

		assertPdf("espacios", pdfService.generarPdfEspacios(new ReporteEspaciosDto(ahora, filtros,
				List.of(new ReporteEspaciosDto.PorEspacio(1L, "Auditorio", "Auditorio",
						100, 3, 4, 400, 300, 75)))));
	}

	private void assertPdf(String nombre, byte[] pdf) {
		assertTrue(pdf.length > 2000);
		assertEquals("%PDF-", new String(pdf, 0, 5, StandardCharsets.US_ASCII));
		String directorio = System.getProperty("reportes.pdf.visual.dir");
		if (directorio != null && !directorio.isBlank()) {
			try {
				java.nio.file.Path ruta = java.nio.file.Path.of(directorio);
				java.nio.file.Files.createDirectories(ruta);
				java.nio.file.Files.write(ruta.resolve(nombre + ".pdf"), pdf);
			} catch (java.io.IOException exception) {
				throw new AssertionError("No fue posible guardar la muestra visual", exception);
			}
		}
	}

}
