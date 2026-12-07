package eventoitch.reportes.service.impl;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;
import java.util.stream.Collectors;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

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
import eventoitch.reportes.dto.response.FiltrosAplicadosDto;
import eventoitch.reportes.dto.response.ReporteAsistenciaResumenDto;
import eventoitch.reportes.dto.response.ReporteCategoriasDto;
import eventoitch.reportes.dto.response.ReporteEspaciosDto;
import eventoitch.reportes.dto.response.ReporteEventosDto;
import eventoitch.reportes.dto.response.ReporteInscripcionesDto;
import eventoitch.reportes.dto.response.ReporteParticipacionEstudianteDto;
import eventoitch.reportes.service.ReporteService;
import feign.FeignException;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class ReporteServiceImpl implements ReporteService {

	private static final ZoneId ZONA = ZoneId.of("America/Mexico_City");

	private final EventoClient eventoClient;
	private final eventoitch.reportes.security.AccesoRecursos accesoSeguridad;
	private final CategoriaClient categoriaClient;
	private final InscripcionClient inscripcionClient;
	private final AsistenciaClient asistenciaClient;
	private final UsuarioClient usuarioClient;
	private final EspacioClient espacioClient;
	private final AgendaClient agendaClient;

	@Override
	public ReporteEventosDto generarReporteEventos(ReporteFiltroDto filtro) {
		return ejecutar(() -> {
			List<EventoClientDto> eventos = eventosFiltrados(filtro);
			Map<Long, CategoriaClientDto> categorias = categoriasPorId();
			long cancelados = contarEstado(eventos, "CANCELADO");
			Map<Long, Long> cantidades = eventos.stream().collect(Collectors.groupingBy(
					EventoClientDto::categoriaId, Collectors.counting()));
			List<ReporteEventosDto.PorCategoria> porCategoria = cantidades.entrySet().stream()
					.map(entry -> new ReporteEventosDto.PorCategoria(entry.getKey(),
							nombreCategoria(categorias, entry.getKey()), entry.getValue()))
					.sorted(Comparator.comparingLong(ReporteEventosDto.PorCategoria::eventos)
							.reversed()).toList();
			List<ReporteEventosDto.Detalle> detalle = eventos.stream()
					.map(evento -> new ReporteEventosDto.Detalle(evento.id(), evento.titulo(),
							evento.estado(), evento.categoriaId(),
							nombreCategoria(categorias, evento.categoriaId()), evento.cupoMaximo()))
					.sorted(Comparator.comparing(ReporteEventosDto.Detalle::titulo,
							Comparator.nullsLast(String.CASE_INSENSITIVE_ORDER))).toList();
			return new ReporteEventosDto(ahora(), FiltrosAplicadosDto.desde(filtro),
					new ReporteEventosDto.Resumen(eventos.size(),
							contarEstado(eventos, "PROGRAMADO"),
							contarEstado(eventos, "FINALIZADO"), cancelados,
							contarEstado(eventos, "EN_RIESGO"),
							porcentaje(cancelados, eventos.size())), porCategoria, detalle);
		});
	}

	@Override
	public ReporteInscripcionesDto generarReporteInscripciones(ReporteFiltroDto filtro) {
		return ejecutar(() -> {
			List<EventoClientDto> eventos = eventosFiltrados(filtro);
			Map<Long, EventoClientDto> eventosPorId = mapaEventos(eventos);
			List<InscripcionClientDto> inscripciones = inscripciones(filtro,
					eventosPorId.keySet());
			Map<Long, List<InscripcionClientDto>> porEvento = inscripciones.stream()
					.collect(Collectors.groupingBy(InscripcionClientDto::eventoId));
			List<ReporteInscripcionesDto.PorEvento> filas = eventos.stream().map(evento -> {
				List<InscripcionClientDto> lista = porEvento.getOrDefault(evento.id(), List.of());
				long inscritas = contarInscripciones(lista, "INSCRITO");
				return new ReporteInscripcionesDto.PorEvento(evento.id(), evento.titulo(),
						evento.cupoMaximo(), lista.size(), inscritas,
						contarInscripciones(lista, "CANCELADO"),
						contarInscripciones(lista, "EN_LISTA_ESPERA"),
						porcentaje(inscritas, valorPositivo(evento.cupoMaximo())));
			}).sorted(Comparator.comparingLong(ReporteInscripcionesDto.PorEvento::inscripciones)
					.reversed()).toList();
			return new ReporteInscripcionesDto(ahora(), FiltrosAplicadosDto.desde(filtro),
					new ReporteInscripcionesDto.Resumen(inscripciones.size(),
							contarInscripciones(inscripciones, "INSCRITO"),
							contarInscripciones(inscripciones, "CANCELADO"),
							contarInscripciones(inscripciones, "EN_LISTA_ESPERA")), filas);
		});
	}

	@Override
	public ReporteAsistenciaResumenDto generarReporteAsistencia(ReporteFiltroDto filtro) {
		return ejecutar(() -> {
			List<EventoClientDto> eventos = eventosFiltrados(filtro);
			Map<Long, EventoClientDto> eventosPorId = mapaEventos(eventos);
			List<InscripcionClientDto> inscripciones = inscripciones(filtro,
					eventosPorId.keySet()).stream()
					.filter(i -> "INSCRITO".equals(i.estado())).toList();
			List<AsistenciaClientDto> asistencias = asistencias(filtro,
					eventosPorId.keySet()).stream().filter(this::asistenciaValida).toList();
			Set<Participacion> confirmados = inscripciones.stream()
					.map(i -> new Participacion(i.eventoId(), i.estudianteId()))
					.collect(Collectors.toSet());
			List<AsistenciaClientDto> asistenciasConfirmadas = asistencias.stream()
					.filter(a -> confirmados.contains(new Participacion(
							a.idEvento(), a.idEstudiante()))).toList();
			Set<Participacion> presentes = asistenciasConfirmadas.stream()
					.map(a -> new Participacion(a.idEvento(), a.idEstudiante()))
					.collect(Collectors.toSet());
			List<ReporteAsistenciaResumenDto.PorEvento> filas = eventos.stream().map(evento -> {
				long inscritosEvento = confirmados.stream()
						.filter(p -> evento.id().equals(p.eventoId())).count();
				long presentesEvento = presentes.stream()
						.filter(p -> evento.id().equals(p.eventoId())).count();
				List<AsistenciaClientDto> registros = asistenciasConfirmadas.stream()
						.filter(a -> evento.id().equals(a.idEvento())).toList();
				return new ReporteAsistenciaResumenDto.PorEvento(evento.id(), evento.titulo(),
						inscritosEvento, presentesEvento, Math.max(0, inscritosEvento - presentesEvento),
						porcentaje(presentesEvento, inscritosEvento), contarMetodo(registros, "QR"),
						contarMetodo(registros, "MANUAL"));
			}).sorted(Comparator.comparingLong(ReporteAsistenciaResumenDto.PorEvento::asistentes)
					.reversed()).toList();
			long qr = contarMetodo(asistenciasConfirmadas, "QR");
			long manual = contarMetodo(asistenciasConfirmadas, "MANUAL");
			return new ReporteAsistenciaResumenDto(ahora(), FiltrosAplicadosDto.desde(filtro),
					new ReporteAsistenciaResumenDto.Resumen(confirmados.size(), presentes.size(),
							Math.max(0, confirmados.size() - presentes.size()),
							porcentaje(presentes.size(), confirmados.size()), qr, manual), filas);
		});
	}

	@Override
	public ReporteParticipacionEstudianteDto generarParticipacionEstudiante(
			Long estudianteId, ReporteFiltroDto filtro) {
		return ejecutar(() -> {
			UsuarioClientDto usuario = usuarioClient.obtenerInterno(estudianteId);
			List<EventoClientDto> eventos = eventosFiltrados(filtro);
			Map<Long, EventoClientDto> eventosPorId = mapaEventos(eventos);
			List<InscripcionClientDto> inscripciones = inscripcionClient.listar(
					filtro.getEventoId(), estudianteId, filtro.getEstadoInscripcion(),
					null, null, null).stream()
					.filter(i -> eventosPorId.containsKey(i.eventoId()))
					.filter(i -> "INSCRITO".equals(i.estado())).toList();
			List<AsistenciaClientDto> asistencias = asistenciaClient.listar().stream()
					.filter(this::asistenciaValida)
					.filter(a -> estudianteId.equals(a.idEstudiante()))
					.filter(a -> eventosPorId.containsKey(a.idEvento())).toList();
			Set<Long> eventosAsistidos = asistencias.stream()
					.map(AsistenciaClientDto::idEvento).collect(Collectors.toSet());
			Map<Long, Long> registros = asistencias.stream().collect(Collectors.groupingBy(
					AsistenciaClientDto::idEvento, Collectors.counting()));
			List<ReporteParticipacionEstudianteDto.EventoParticipacion> filas = inscripciones.stream()
					.map(inscripcion -> new ReporteParticipacionEstudianteDto.EventoParticipacion(
							inscripcion.eventoId(), eventosPorId.get(inscripcion.eventoId()).titulo(),
							inscripcion.estado(), inscripcion.fechaInscripcion(),
							eventosAsistidos.contains(inscripcion.eventoId()),
							registros.getOrDefault(inscripcion.eventoId(), 0L)))
					.sorted(Comparator.comparing(
							ReporteParticipacionEstudianteDto.EventoParticipacion::fechaInscripcion,
							Comparator.nullsLast(Comparator.naturalOrder()))).toList();
			long total = filas.size();
			long asistidos = filas.stream()
					.filter(ReporteParticipacionEstudianteDto.EventoParticipacion::asistio).count();
			return new ReporteParticipacionEstudianteDto(ahora(),
					FiltrosAplicadosDto.desde(filtro), estudianteId, usuario.nombreCompleto(),
					new ReporteParticipacionEstudianteDto.Resumen(total, asistidos,
							Math.max(0, total - asistidos), porcentaje(asistidos, total)), filas);
		});
	}

	@Override
	public ReporteCategoriasDto generarReporteCategorias(ReporteFiltroDto filtro) {
		return ejecutar(() -> {
			List<EventoClientDto> eventos = eventosFiltrados(filtro);
			Map<Long, EventoClientDto> eventosPorId = mapaEventos(eventos);
			Map<Long, CategoriaClientDto> categorias = categoriasPorId();
			List<InscripcionClientDto> inscripciones = inscripciones(filtro,
					eventosPorId.keySet()).stream()
					.filter(i -> !"CANCELADO".equals(i.estado())).toList();
			Set<Participacion> inscritosConfirmados = inscripciones.stream()
					.filter(i -> "INSCRITO".equals(i.estado()))
					.map(i -> new Participacion(i.eventoId(), i.estudianteId()))
					.collect(Collectors.toSet());
			Set<Participacion> asistentes = asistencias(filtro, eventosPorId.keySet()).stream()
					.filter(this::asistenciaValida)
					.map(a -> new Participacion(a.idEvento(), a.idEstudiante()))
					.filter(inscritosConfirmados::contains)
					.collect(Collectors.toSet());
			Set<Long> categoriasIncluidas = eventos.stream().map(EventoClientDto::categoriaId)
					.collect(Collectors.toSet());
			List<ReporteCategoriasDto.PorCategoria> filas = categoriasIncluidas.stream().map(id -> {
				Set<Long> eventosCategoria = eventos.stream()
						.filter(e -> java.util.Objects.equals(id, e.categoriaId()))
						.map(EventoClientDto::id).collect(Collectors.toSet());
				long totalInscripciones = inscripciones.stream()
						.filter(i -> eventosCategoria.contains(i.eventoId())).count();
				long totalAsistentes = asistentes.stream()
						.filter(a -> eventosCategoria.contains(a.eventoId())).count();
				return new ReporteCategoriasDto.PorCategoria(id, nombreCategoria(categorias, id),
						eventosCategoria.size(), totalInscripciones, totalAsistentes,
						porcentaje(totalAsistentes, totalInscripciones));
			}).sorted(Comparator.comparingLong(ReporteCategoriasDto.PorCategoria::inscripciones)
					.reversed()).toList();
			return new ReporteCategoriasDto(ahora(), FiltrosAplicadosDto.desde(filtro), filas);
		});
	}

	@Override
	public ReporteEspaciosDto generarReporteEspacios(ReporteFiltroDto filtro) {
		return ejecutar(() -> {
			List<EventoClientDto> eventos = eventosFiltrados(filtro);
			Map<Long, EventoClientDto> eventosPorId = mapaEventos(eventos);
			List<EspacioClientDto> espacios = espacioClient.listar().stream()
					.filter(e -> filtro.getEspacioId() == null
							|| filtro.getEspacioId().equals(e.id())).toList();
			Map<Long, AcumuladorEspacio> acumuladores = new HashMap<>();
			for (EspacioClientDto espacio : espacios) {
				acumuladores.put(espacio.id(), new AcumuladorEspacio(espacio));
			}
			List<AgendaClientDto> agendas = agendaClient.listar(filtro.getEventoId(),
					filtro.getEspacioId(), filtro.getFechaInicio(), filtro.getFechaFin(), null, null)
					.stream().filter(a -> eventosPorId.containsKey(a.eventoId())).toList();
			Map<Long, Long> espacioPorSesion = new HashMap<>();
			Map<Long, Long> espacioPredeterminadoPorEvento = new HashMap<>();
			for (AgendaClientDto agenda : agendas) {
				Long espacioId = agenda.espacioId();
				AcumuladorEspacio acumulador = acumuladores.get(espacioId);
				if (acumulador == null) {
					continue;
				}
				List<SesionAgendaClientDto> sesiones = sesionesEnRango(agenda.sesiones(), filtro);
				boolean sinSesiones = agenda.sesiones() == null || agenda.sesiones().isEmpty();
				long usos = sinSesiones && "RESERVADO".equals(agenda.estadoDisponibilidad())
						? 1 : sesiones.size();
				if (usos == 0) {
					continue;
				}
				acumulador.eventos.add(agenda.eventoId());
				acumulador.sesiones += usos;
				acumulador.capacidadDisponible += (long) valorPositivo(acumulador.espacio.capacidad()) * usos;
				espacioPredeterminadoPorEvento.putIfAbsent(agenda.eventoId(), espacioId);
				for (SesionAgendaClientDto sesion : sesiones) {
					espacioPorSesion.put(sesion.id(), espacioId);
				}
			}
			for (AsistenciaClientDto asistencia : asistencias(filtro,
					eventosPorId.keySet()).stream().filter(this::asistenciaValida).toList()) {
				Long espacioId = asistencia.sesionId() == null ? null
						: espacioPorSesion.get(asistencia.sesionId());
				if (espacioId == null) {
					espacioId = espacioPredeterminadoPorEvento.get(asistencia.idEvento());
				}
				AcumuladorEspacio acumulador = acumuladores.get(espacioId);
				if (acumulador != null) {
					String unidad = asistencia.sesionId() == null
							? "evento-" + asistencia.idEvento() : "sesion-" + asistencia.sesionId();
					acumulador.asistencias.add(unidad + "-estudiante-" + asistencia.idEstudiante());
				}
			}
			List<ReporteEspaciosDto.PorEspacio> filas = acumuladores.values().stream()
					.map(a -> new ReporteEspaciosDto.PorEspacio(a.espacio.id(), a.espacio.nombre(),
							a.espacio.tipo(), a.espacio.capacidad(), a.eventos.size(), a.sesiones,
							a.capacidadDisponible, a.asistencias.size(),
							porcentaje(a.asistencias.size(), a.capacidadDisponible)))
					.sorted(Comparator.comparingLong(ReporteEspaciosDto.PorEspacio::sesiones)
							.reversed()).toList();
			return new ReporteEspaciosDto(ahora(), FiltrosAplicadosDto.desde(filtro), filas);
		});
	}

	private List<EventoClientDto> eventosFiltrados(ReporteFiltroDto filtro) {
		Set<Long> eventosEnRango = null;
		if (filtro.getFechaInicio() != null || filtro.getFechaFin() != null) {
			eventosEnRango = agendaClient.listar(filtro.getEventoId(), filtro.getEspacioId(),
					filtro.getFechaInicio(), filtro.getFechaFin(), null, null).stream()
					.map(AgendaClientDto::eventoId).collect(Collectors.toSet());
		}
		Set<Long> idsEnRango = eventosEnRango;
		return eventoClient.listar().stream()
				.filter(e -> accesoSeguridad.eventoReporte(e.id(),e.organizadorId()))
				.filter(e -> filtro.getEventoId() == null || filtro.getEventoId().equals(e.id()))
				.filter(e -> filtro.getCategoriaId() == null
						|| filtro.getCategoriaId().equals(e.categoriaId()))
				.filter(e -> filtro.getEspacioId() == null
						|| filtro.getEspacioId().equals(e.espacioId()))
				.filter(e -> filtro.getEstadoEvento() == null
						|| filtro.getEstadoEvento().equals(e.estado()))
				.filter(e -> idsEnRango == null || idsEnRango.contains(e.id())).toList();
	}

	private List<InscripcionClientDto> inscripciones(ReporteFiltroDto filtro,
			Set<Long> eventos) {
		return inscripcionClient.listar(filtro.getEventoId(), null,
				filtro.getEstadoInscripcion(), null, null, null).stream()
				.filter(i -> eventos.contains(i.eventoId())).toList();
	}

	private List<AsistenciaClientDto> asistencias(ReporteFiltroDto filtro,
			Set<Long> eventos) {
		List<AsistenciaClientDto> resultado = filtro.getEventoId() == null
				? asistenciaClient.listar()
				: asistenciaClient.listarPorEvento(filtro.getEventoId());
		return resultado.stream().filter(a -> eventos.contains(a.idEvento())).toList();
	}

	private Map<Long, CategoriaClientDto> categoriasPorId() {
		return categoriaClient.listar().stream().collect(Collectors.toMap(
				CategoriaClientDto::id, categoria -> categoria, (primera, segunda) -> primera));
	}

	private Map<Long, EventoClientDto> mapaEventos(List<EventoClientDto> eventos) {
		return eventos.stream().collect(Collectors.toMap(EventoClientDto::id,
				evento -> evento, (primero, segundo) -> primero));
	}

	private String nombreCategoria(Map<Long, CategoriaClientDto> categorias, Long id) {
		CategoriaClientDto categoria = categorias.get(id);
		return categoria == null || categoria.nombre() == null
				? "Sin categoria" : categoria.nombre();
	}

	private List<SesionAgendaClientDto> sesionesEnRango(List<SesionAgendaClientDto> sesiones,
			ReporteFiltroDto filtro) {
		if (sesiones == null) {
			return List.of();
		}
		return sesiones.stream()
				.filter(s -> "RESERVADO".equals(s.estadoDisponibilidad()))
				.filter(s -> fechaEnRango(s.fecha(), filtro)).toList();
	}

	private boolean fechaEnRango(LocalDate fecha, ReporteFiltroDto filtro) {
		if (fecha == null) {
			return filtro.getFechaInicio() == null && filtro.getFechaFin() == null;
		}
		return (filtro.getFechaInicio() == null || !fecha.isBefore(filtro.getFechaInicio()))
				&& (filtro.getFechaFin() == null || !fecha.isAfter(filtro.getFechaFin()));
	}

	private boolean asistenciaValida(AsistenciaClientDto asistencia) {
		return Boolean.TRUE.equals(asistencia.asistio())
				&& Integer.valueOf(1).equals(asistencia.estatus())
				&& asistencia.idEvento() != null && asistencia.idEstudiante() != null;
	}

	private long contarEstado(List<EventoClientDto> eventos, String estado) {
		return eventos.stream().filter(e -> estado.equals(e.estado())).count();
	}

	private long contarInscripciones(List<InscripcionClientDto> inscripciones, String estado) {
		return inscripciones.stream().filter(i -> estado.equals(i.estado())).count();
	}

	private long contarMetodo(List<AsistenciaClientDto> asistencias, String metodo) {
		return asistencias.stream().filter(a -> metodo.equals(a.metodoValidacion())).count();
	}

	private int valorPositivo(Integer valor) {
		return valor == null || valor <= 0 ? 0 : valor;
	}

	private double porcentaje(long numerador, long denominador) {
		if (denominador <= 0) {
			return 0;
		}
		return Math.round((numerador * 10000.0 / denominador)) / 100.0;
	}

	private LocalDateTime ahora() {
		return LocalDateTime.now(ZONA);
	}

	private <T> T ejecutar(Supplier<T> operacion) {
		try {
			return operacion.get();
		} catch (FeignException.NotFound exception) {
			throw new ResponseStatusException(HttpStatus.NOT_FOUND,
					"No se encontro uno de los recursos requeridos para el reporte", exception);
		} catch (FeignException exception) {
			throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
					"No fue posible consultar los microservicios para generar el reporte", exception);
		}
	}

	private record Participacion(Long eventoId, Long estudianteId) { }

	private static final class AcumuladorEspacio {
		private final EspacioClientDto espacio;
		private final Set<Long> eventos = new HashSet<>();
		private final Set<String> asistencias = new HashSet<>();
		private long sesiones;
		private long capacidadDisponible;

		private AcumuladorEspacio(EspacioClientDto espacio) {
			this.espacio = espacio;
		}
	}
}
