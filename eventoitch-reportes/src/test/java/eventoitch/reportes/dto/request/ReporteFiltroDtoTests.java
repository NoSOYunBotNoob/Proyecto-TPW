package eventoitch.reportes.dto.request;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;

import org.junit.jupiter.api.Test;

class ReporteFiltroDtoTests {

	@Test
	void aceptaRangoCompletoOParcialValido() {
		ReporteFiltroDto filtro = new ReporteFiltroDto();
		assertTrue(filtro.isRangoFechasValido());
		filtro.setFechaInicio(LocalDate.of(2026, 1, 1));
		assertTrue(filtro.isRangoFechasValido());
		filtro.setFechaFin(LocalDate.of(2026, 1, 31));
		assertTrue(filtro.isRangoFechasValido());
	}

	@Test
	void rechazaRangoInvertido() {
		ReporteFiltroDto filtro = new ReporteFiltroDto();
		filtro.setFechaInicio(LocalDate.of(2026, 2, 1));
		filtro.setFechaFin(LocalDate.of(2026, 1, 31));
		assertFalse(filtro.isRangoFechasValido());
	}
}
