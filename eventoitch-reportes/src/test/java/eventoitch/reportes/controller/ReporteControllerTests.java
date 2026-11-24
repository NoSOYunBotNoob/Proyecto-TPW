package eventoitch.reportes.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;

import eventoitch.reportes.dto.response.FiltrosAplicadosDto;
import eventoitch.reportes.dto.response.ReporteEventosDto;
import eventoitch.reportes.service.ReportePdfService;
import eventoitch.reportes.service.ReporteService;

class ReporteControllerTests {

	private ReporteService reporteService;
	private ReportePdfService pdfService;
	private MockMvc mvc;

	@BeforeEach
	void preparar() {
		reporteService = mock(ReporteService.class);
		pdfService = mock(ReportePdfService.class);
		LocalValidatorFactoryBean validator = new LocalValidatorFactoryBean();
		validator.afterPropertiesSet();
		mvc = MockMvcBuilders.standaloneSetup(
				new ReporteController(reporteService, pdfService))
				.setValidator(validator).build();
	}

	@Test
	void devuelveReporteJsonConFiltros() throws Exception {
		ReporteEventosDto reporte = reporteEventos();
		when(reporteService.generarReporteEventos(any())).thenReturn(reporte);

		mvc.perform(get("/api/reportes/eventos").param("estadoEvento", "FINALIZADO"))
				.andExpect(status().isOk())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
				.andExpect(jsonPath("$.resumen.total").value(1))
				.andExpect(jsonPath("$.eventos[0].titulo").value("Conferencia"));
	}

	@Test
	void devuelvePdfConNombreYTipoCorrectos() throws Exception {
		ReporteEventosDto reporte = reporteEventos();
		byte[] pdf = "%PDF-prueba".getBytes(java.nio.charset.StandardCharsets.US_ASCII);
		when(reporteService.generarReporteEventos(any())).thenReturn(reporte);
		when(pdfService.generarPdfEventos(reporte)).thenReturn(pdf);

		mvc.perform(get("/api/reportes/eventos/pdf"))
				.andExpect(status().isOk())
				.andExpect(content().contentType(MediaType.APPLICATION_PDF))
				.andExpect(header().string(HttpHeaders.CONTENT_DISPOSITION,
						"inline; filename=\"reporte-eventos.pdf\""))
				.andExpect(content().bytes(pdf));
	}

	@Test
	void rechazaRangoDeFechasInvertido() throws Exception {
		mvc.perform(get("/api/reportes/eventos")
				.param("fechaInicio", "2026-02-01")
				.param("fechaFin", "2026-01-31"))
				.andExpect(status().isBadRequest());
	}

	private ReporteEventosDto reporteEventos() {
		return new ReporteEventosDto(LocalDateTime.of(2026, 11, 23, 10, 0),
				new FiltrosAplicadosDto(null, null, null, null, null, "FINALIZADO", null),
				new ReporteEventosDto.Resumen(1, 0, 1, 0, 0, 0),
				List.of(new ReporteEventosDto.PorCategoria(1L, "Academica", 1)),
				List.of(new ReporteEventosDto.Detalle(1L, "Conferencia", "FINALIZADO",
						1L, "Academica", 100)));
	}
}
