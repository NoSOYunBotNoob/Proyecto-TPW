package eventoitch.reportes.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.nullable;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import eventoitch.reportes.client.AgendaClient;
import eventoitch.reportes.client.AsistenciaClient;
import eventoitch.reportes.client.CategoriaClient;
import eventoitch.reportes.client.EspacioClient;
import eventoitch.reportes.client.EventoClient;
import eventoitch.reportes.client.InscripcionClient;
import eventoitch.reportes.client.UsuarioClient;
import eventoitch.reportes.dto.client.AgendaClientDto;
import eventoitch.reportes.dto.client.AsistenciaClientDto;
import eventoitch.reportes.dto.client.CategoriaClientDto;
import eventoitch.reportes.dto.client.EspacioClientDto;
import eventoitch.reportes.dto.client.EventoClientDto;
import eventoitch.reportes.dto.client.InscripcionClientDto;
import eventoitch.reportes.dto.client.SesionAgendaClientDto;
import eventoitch.reportes.dto.client.UsuarioClientDto;
import eventoitch.reportes.dto.request.ReporteFiltroDto;

class ReporteServiceImplTests {

	private EventoClient eventos;
	private CategoriaClient categorias;
	private InscripcionClient inscripciones;
	private AsistenciaClient asistencias;
	private UsuarioClient usuarios;
	private EspacioClient espacios;
	private AgendaClient agendas;
	private ReporteServiceImpl servicio;

	private final EventoClientDto eventoUno = new EventoClientDto(1L, "Conferencia",
			"", 7L, 20L, 1L, 100, false, "FINALIZADO", true);
	private final EventoClientDto eventoDos = new EventoClientDto(2L, "Taller",
			"", 7L, 20L, 1L, 50, false, "CANCELADO", true);
	private final List<InscripcionClientDto> datosInscripciones = List.of(
			new InscripcionClientDto(1L, 1L, 30L, 10L,
					LocalDateTime.of(2026, 1, 1, 10, 0), "INSCRITO", null, false, null),
			new InscripcionClientDto(2L, 1L, 30L, 11L,
					LocalDateTime.of(2026, 1, 2, 10, 0), "EN_LISTA_ESPERA", 1L, false, null),
			new InscripcionClientDto(3L, 2L, 31L, 12L,
					LocalDateTime.of(2026, 1, 3, 10, 0), "CANCELADO", null, false, null));
	private final AsistenciaClientDto asistenciaUno = new AsistenciaClientDto(1L, 1L,
			1L, 10L, LocalDate.of(2026, 2, 1),
			LocalDateTime.of(2026, 2, 1, 9, 0), "QR", true, 1, 100L);

	@BeforeEach
	void preparar() {
		eventos = mock(EventoClient.class);
		categorias = mock(CategoriaClient.class);
		inscripciones = mock(InscripcionClient.class);
		asistencias = mock(AsistenciaClient.class);
		usuarios = mock(UsuarioClient.class);
		espacios = mock(EspacioClient.class);
		agendas = mock(AgendaClient.class);
		servicio = new ReporteServiceImpl(eventos, categorias, inscripciones,
				asistencias, usuarios, espacios, agendas);

		when(eventos.listar()).thenReturn(List.of(eventoUno, eventoDos));
		when(categorias.listar()).thenReturn(List.of(
				new CategoriaClientDto(7L, "Academica", "", "#000", true)));
		when(inscripciones.listar(nullable(Long.class), nullable(Long.class),
				nullable(String.class), nullable(Long.class), nullable(Integer.class),
				nullable(Integer.class))).thenReturn(datosInscripciones);
		when(asistencias.listar()).thenReturn(List.of(asistenciaUno));
		when(asistencias.listarPorEvento(1L)).thenReturn(List.of(asistenciaUno));
		when(usuarios.obtenerInterno(10L)).thenReturn(new UsuarioClientDto(10L,
				"Ana", "Lopez", "ana@itch.mx", null, true, "ESTUDIANTE"));
		when(espacios.listar()).thenReturn(List.of(new EspacioClientDto(20L,
				"Auditorio", null, 1L, "Auditorio", 100, false,
				"Edificio A", "DISPONIBLE", true)));
		SesionAgendaClientDto sesion = new SesionAgendaClientDto(100L, 30L, 1L,
				20L, LocalDate.of(2026, 2, 1), LocalDate.of(2026, 2, 1),
				LocalTime.of(9, 0), LocalTime.of(10, 0), "RESERVADO", false, 0L);
		AgendaClientDto agenda = new AgendaClientDto(30L, 1L, 20L,
				LocalDate.of(2026, 2, 1), LocalDate.of(2026, 2, 1),
				LocalDate.of(2026, 2, 1), LocalDate.of(2026, 2, 1),
				LocalTime.of(9, 0), LocalTime.of(10, 0), "RESERVADO", true,
				null, null, false, List.of(sesion));
		when(agendas.listar(nullable(Long.class), nullable(Long.class),
				nullable(LocalDate.class), nullable(LocalDate.class),
				nullable(Integer.class), nullable(Integer.class))).thenReturn(List.of(agenda));
	}

	@Test
	void calculaReporteGeneralDeEventos() {
		var reporte = servicio.generarReporteEventos(new ReporteFiltroDto());
		assertEquals(2, reporte.resumen().total());
		assertEquals(1, reporte.resumen().cancelados());
		assertEquals(50.0, reporte.resumen().porcentajeCancelacion());
		assertEquals(2, reporte.eventosPorCategoria().getFirst().eventos());
	}

	@Test
	void calculaInscripcionesYOcupacion() {
		var reporte = servicio.generarReporteInscripciones(new ReporteFiltroDto());
		assertEquals(3, reporte.resumen().total());
		assertEquals(1, reporte.resumen().activas());
		assertEquals(1.0, reporte.eventos().getFirst().porcentajeOcupacion());
	}

	@Test
	void calculaAsistentesSobreInscripcionesConfirmadas() {
		var reporte = servicio.generarReporteAsistencia(new ReporteFiltroDto());
		assertEquals(1, reporte.resumen().inscritosConfirmados());
		assertEquals(1, reporte.resumen().asistentes());
		assertEquals(0, reporte.resumen().ausentes());
		assertEquals(100.0, reporte.resumen().porcentajeAsistencia());
	}

	@Test
	void calculaParticipacionIndividual() {
		var reporte = servicio.generarParticipacionEstudiante(10L,
				new ReporteFiltroDto());
		assertEquals("Ana Lopez", reporte.estudiante());
		assertEquals(1, reporte.resumen().eventosInscritos());
		assertEquals(1, reporte.resumen().eventosAsistidos());
	}

	@Test
	void agrupaPorCategoria() {
		var reporte = servicio.generarReporteCategorias(new ReporteFiltroDto());
		assertEquals(1, reporte.categorias().size());
		assertEquals(2, reporte.categorias().getFirst().eventos());
		assertEquals(2, reporte.categorias().getFirst().inscripciones());
		assertEquals(1, reporte.categorias().getFirst().asistentes());
	}

	@Test
	void calculaUsoDelEspacioPorSesion() {
		var reporte = servicio.generarReporteEspacios(new ReporteFiltroDto());
		var auditorio = reporte.espacios().getFirst();
		assertEquals(1, auditorio.eventos());
		assertEquals(1, auditorio.sesiones());
		assertEquals(100, auditorio.capacidadDisponible());
		assertEquals(1, auditorio.asistencias());
		assertEquals(1.0, auditorio.porcentajeUtilizacion());
	}
}
