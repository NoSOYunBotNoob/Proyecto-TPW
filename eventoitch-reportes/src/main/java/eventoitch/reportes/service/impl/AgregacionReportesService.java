package eventoitch.reportes.service.impl;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.*;
import java.util.stream.Collectors;
import eventoitch.reportes.client.*;
import eventoitch.reportes.dto.client.*;
import eventoitch.reportes.dto.request.ReporteFiltroDto;
import eventoitch.reportes.dto.response.*;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
    public class AgregacionReportesService {
    private final AgendaClient agendaClient;
    private final InscripcionClient inscripcionClient;
    private final AsistenciaClient asistenciaClient;
    private final CategoriaClient categoriaClient;
    private final EspacioClient espacioClient;
    private final UsuarioClient usuarioClient;
    private static final ZoneId ZONA = ZoneId.of("America/Mexico_City");
    private record Datos(List<EventoClientDto> eventos, List<AgendaClientDto> agendas,
        List<InscripcionClientDto> inscripciones, MetricasParticipacion metricas, LocalDateTime generadoEn) {
        Set<Long> ids() { return eventos.stream().map(EventoClientDto::id).collect(Collectors.toSet()); }
    }

    public ReporteEventosDto eventos(ReporteFiltroDto filtro, List<EventoClientDto> permitidos) {
        Datos datos = datos(filtro, permitidos, false, false);
        Map<Long, CategoriaClientDto> categorias = datos.eventos().isEmpty() ? Map.of() : categorias();
        List<ReporteEventosDto.PorCategoria> porCategoria = datos.eventos().stream()
            .collect(Collectors.groupingBy(EventoClientDto::categoriaId, Collectors.counting())).entrySet().stream()
            .map(e -> new ReporteEventosDto.PorCategoria(e.getKey(), categoria(categorias, e.getKey()), e.getValue()))
            .sorted(Comparator.comparing(ReporteEventosDto.PorCategoria::categoria)).toList();
        List<ReporteEventosDto.Detalle> detalle = datos.eventos().stream().map(e -> new ReporteEventosDto.Detalle(
            e.id(), e.titulo(), e.estado(), e.categoriaId(), categoria(categorias, e.categoriaId()), e.cupoMaximo())).toList();
        long cancelados = estadoEvento(datos,"CANCELADO");
        return new ReporteEventosDto(datos.generadoEn(), FiltrosAplicadosDto.desde(filtro), new ReporteEventosDto.Resumen(
            datos.eventos().size(), estadoEvento(datos,"PROGRAMADO"), estadoEvento(datos,"FINALIZADO"), cancelados,
            estadoEvento(datos,"EN_RIESGO"), porcentajeCero(cancelados, datos.eventos().size())), porCategoria, detalle);
    }

    public ReporteInscripcionesDto inscripciones(ReporteFiltroDto filtro, List<EventoClientDto> permitidos) {
        Datos datos = datos(filtro, permitidos, true, false);
        List<ReporteInscripcionesDto.PorEvento> eventos = new ArrayList<>();
        for (EventoClientDto evento : datos.eventos()) {
            List<InscripcionClientDto> filas = datos.inscripciones().stream().filter(i -> evento.id().equals(i.eventoId())).toList();
            List<ReporteInscripcionesDto.PorAgenda> agendas = new ArrayList<>();
            long plazas = 0, confirmadasConOferta = 0;
            for (AgendaClientDto agenda : datos.agendas().stream().filter(a -> evento.id().equals(a.eventoId())).toList()) {
                List<InscripcionClientDto> propias = filas.stream().filter(i -> agenda.id().equals(i.agendaId())).toList();
                boolean ofertada = Boolean.TRUE.equals(agenda.publicada()) && "RESERVADO".equals(agenda.estadoDisponibilidad())
                    && agenda.sesiones().stream().anyMatch(s -> "RESERVADO".equals(s.estadoDisponibilidad()));
                long activas = contar(propias,"INSCRITO");
                if (ofertada) { plazas += evento.cupoMaximo();
                    confirmadasConOferta += activas;
                }
                agendas.add(new ReporteInscripcionesDto.PorAgenda(agenda.id(), evento.cupoMaximo(), ofertada, activas,
                    contar(propias,"CANCELADO"), contar(propias,"EN_LISTA_ESPERA"),
                    ofertada ? MetricasParticipacion.porcentaje(activas, evento.cupoMaximo()) : null));
            }
            eventos.add(new ReporteInscripcionesDto.PorEvento(evento.id(), evento.titulo(), evento.cupoMaximo(), filas.size(),
                contar(filas,"INSCRITO"), contar(filas,"CANCELADO"), contar(filas,"EN_LISTA_ESPERA"),
                MetricasParticipacion.porcentaje(confirmadasConOferta, plazas), personas(filas), plazas,
                contar(filas,"INSCRITO")-confirmadasConOferta, agendas));
        }
        Set<Long> agendasIncluidas = datos.agendas().stream().map(AgendaClientDto::id).collect(Collectors.toSet());
        Map<String, Long> perfiles = new TreeMap<>();
        for (Long id : datos.inscripciones().stream().map(InscripcionClientDto::estudianteId).distinct().sorted().toList()) {
            UsuarioClientDto usuario = usuarioClient.obtenerInterno(id);
            if (usuario == null || !id.equals(usuario.usuarioId()) || usuario.tipoUsuario() == null) throw incompleto("Perfil de participante");
            perfiles.merge(usuario.tipoUsuario(), 1L, Long::sum);
        }
        return new ReporteInscripcionesDto(datos.generadoEn(), FiltrosAplicadosDto.desde(filtro),
            new ReporteInscripcionesDto.Resumen(datos.inscripciones().size(), contar(datos.inscripciones(),"INSCRITO"),
            contar(datos.inscripciones(),"CANCELADO"), contar(datos.inscripciones(),"EN_LISTA_ESPERA"),
            personas(datos.inscripciones()), eventos.stream().mapToLong(ReporteInscripcionesDto.PorEvento::plazasOfertadas).sum(),
            datos.inscripciones().stream().filter(i -> !agendasIncluidas.contains(i.agendaId())).count(),
            eventos.stream().mapToLong(ReporteInscripcionesDto.PorEvento::confirmadasSinOferta).sum(), perfiles), eventos);
    }

    public ReporteAsistenciaResumenDto asistencia(ReporteFiltroDto filtro, List<EventoClientDto> permitidos) {
        Datos datos = datos(filtro, permitidos, true, true);
        List<ReporteAsistenciaResumenDto.PorEvento> filas = datos.eventos().stream().map(evento -> {
            MetricasParticipacion.Resultado r = datos.metricas().resumir(Set.of(evento.id()), null, null);
            return new ReporteAsistenciaResumenDto.PorEvento(evento.id(), evento.titulo(), r.confirmados(), r.presentes(), r.ausentes(),
                r.sesiones().porcentajeAsistencia(), r.qr(), r.manual(), r.sesiones());
        }).toList();
        MetricasParticipacion.Resultado r = datos.metricas().resumir(datos.ids(), null, null);
        return new ReporteAsistenciaResumenDto(datos.generadoEn(), FiltrosAplicadosDto.desde(filtro),
            new ReporteAsistenciaResumenDto.Resumen(r.confirmados(), r.presentes(), r.ausentes(), r.sesiones().porcentajeAsistencia(),
            r.qr(), r.manual(), r.sesiones()), filas);
    }

    public ReporteParticipacionEstudianteDto participacion(Long personaId, ReporteFiltroDto filtro, List<EventoClientDto> permitidos) {
        UsuarioClientDto usuario = usuarioClient.obtenerInterno(personaId);
        if (usuario == null || !personaId.equals(usuario.usuarioId())) throw incompleto("Participante");
        Datos datos = datos(filtro, permitidos, true, true, personaId);
        List<ReporteParticipacionEstudianteDto.EventoParticipacion> filas = new ArrayList<>();
        for (EventoClientDto evento : datos.eventos()) {
            List<InscripcionClientDto> propias = datos.inscripciones().stream().filter(i -> personaId.equals(i.estudianteId())
                && evento.id().equals(i.eventoId()) && "INSCRITO".equals(i.estado())).toList();
            if (propias.isEmpty()) continue;
            MetricasParticipacion.Resultado r = datos.metricas().resumir(Set.of(evento.id()), personaId, null);
            LocalDateTime fecha = propias.stream().map(InscripcionClientDto::fechaInscripcion).min(Comparator.naturalOrder()).orElseThrow();
            filas.add(new ReporteParticipacionEstudianteDto.EventoParticipacion(evento.id(), evento.titulo(),"INSCRITO", fecha,
                r.presentes() > 0, r.sesiones().asistenciasRegistradas(), r.sesiones()));
        }
        MetricasParticipacion.Resultado r = datos.metricas().resumir(datos.ids(), personaId, null);
        return new ReporteParticipacionEstudianteDto(datos.generadoEn(), FiltrosAplicadosDto.desde(filtro), personaId,
            usuario.nombreCompleto(), usuario.tipoUsuario(), new ReporteParticipacionEstudianteDto.Resumen(filas.size(), r.presentes(),
            r.ausentes(), r.sesiones().porcentajeAsistencia(), r.sesiones()), filas);
    }

    public ReporteCategoriasDto categorias(ReporteFiltroDto filtro, List<EventoClientDto> permitidos) {
        Datos datos = datos(filtro, permitidos, true, true);
        Map<Long, CategoriaClientDto> categorias = datos.eventos().isEmpty() ? Map.of() : categorias();
        List<ReporteCategoriasDto.PorCategoria> filas = datos.eventos().stream().map(EventoClientDto::categoriaId).distinct().sorted().map(id -> {
            Set<Long> ids = datos.eventos().stream().filter(e -> id.equals(e.categoriaId())).map(EventoClientDto::id).collect(Collectors.toSet());
            List<InscripcionClientDto> inscripciones = datos.inscripciones().stream().filter(i -> ids.contains(i.eventoId())).toList();
            MetricasParticipacion.Resultado r = datos.metricas().resumir(ids, null, null);
            return new ReporteCategoriasDto.PorCategoria(id, categoria(categorias, id), ids.size(), inscripciones.size(), r.presentes(),
                r.sesiones().porcentajeAsistencia(), r.confirmados(), r.sesiones());
        }).toList();
        return new ReporteCategoriasDto(datos.generadoEn(), FiltrosAplicadosDto.desde(filtro), filas);
    }

    public ReporteEspaciosDto espacios(ReporteFiltroDto filtro, List<EventoClientDto> permitidos) {
        Datos datos = datos(filtro, permitidos, true, true);
        Map<Long, EspacioClientDto> espacios = requerida(espacioClient.listar(),"Espacios").stream()
            .peek(e -> { if (e.id() == null || e.nombre() == null) throw incompleto("Espacios"); })
            .collect(Collectors.toMap(EspacioClientDto::id, e -> e, (a, b) -> { throw incompleto("Espacio duplicado"); }));
        Set<Long> ids = new TreeSet<>(espacios.keySet());
        datos.agendas().forEach(a -> a.sesiones().forEach(s -> ids.add(s.espacioId())));
        List<ReporteEspaciosDto.PorEspacio> filas = new ArrayList<>();
        for (Long id : ids) {
            if (filtro.getEspacioId() != null && !id.equals(filtro.getEspacioId())) continue;
            EspacioClientDto espacio = espacios.get(id);
            boolean conocida = espacio != null && espacio.capacidad() != null && espacio.capacidad() >= 0;
            MetricasParticipacion.Resultado r = datos.metricas().resumir(datos.ids(), null, id);
            long capacidad = conocida ? (long)espacio.capacidad()*r.sesiones().sesionesRealizadas() : 0;
            long eventos = datos.agendas().stream().filter(a -> a.sesiones().stream().anyMatch(s -> id.equals(s.espacioId())
                && !"CANCELADO".equals(s.estadoDisponibilidad()))).map(AgendaClientDto::eventoId).distinct().count();
            filas.add(new ReporteEspaciosDto.PorEspacio(id, espacio == null?"Espacio "+id+" (referencia historica no disponible)":espacio.nombre(),
                espacio == null?"No disponible":espacio.tipo(), conocida?espacio.capacidad():null, eventos, r.sesiones().sesionesRealizadas(),
                capacidad, r.sesiones().asistenciasRegistradas(), conocida && r.sesiones().registrosPorRevisar() == 0
                ? MetricasParticipacion.porcentaje(r.sesiones().asistenciasRegistradas(), capacidad) : null,
                r.sesiones().sesionesProgramadas(), r.sesiones().sesionesPendientes(), r.personasUnicasPresentes(),
                r.sesiones().registrosPorRevisar(), conocida));
        }
        return new ReporteEspaciosDto(datos.generadoEn(), FiltrosAplicadosDto.desde(filtro), filas);
    }

    private Datos datos(ReporteFiltroDto filtro, List<EventoClientDto> permitidos, boolean incluirInscripciones, boolean incluirAsistencia) {
        return datos(filtro, permitidos, incluirInscripciones, incluirAsistencia, null);
    }

    private Datos datos(ReporteFiltroDto filtro, List<EventoClientDto> permitidos, boolean incluirInscripciones, boolean incluirAsistencia, Long personaId) {
        LocalDateTime ahora = LocalDateTime.now(ZONA);
        Set<Long> ids = permitidos.stream().map(EventoClientDto::id).collect(Collectors.toSet());
        List<AgendaClientDto> agendas = new ArrayList<>();
        Map<Long, SesionAgendaClientDto> originales = new HashMap<>();
        if (!ids.isEmpty()) for (AgendaClientDto agenda : requerida(agendaClient.listar(filtro.getEventoId(), null, null, null, null, null),"Agenda")) {
            if (!ids.contains(agenda.eventoId())) continue;
            if (agenda.id() == null || agenda.eliminado() == null || agenda.estadoDisponibilidad() == null || agenda.publicada() == null)
                throw incompleto("Agenda");
            if (Boolean.TRUE.equals(agenda.eliminado())) continue;
            List<SesionAgendaClientDto> sesiones = requerida(agenda.sesiones(),"Sesiones");
            for (SesionAgendaClientDto sesion : sesiones) {
                if (sesion.id() == null || !agenda.id().equals(sesion.agendaId()) || !agenda.eventoId().equals(sesion.eventoId())
                    || sesion.espacioId() == null || sesion.fecha() == null || sesion.horaInicio() == null || sesion.horaFin() == null
                    || !sesion.horaFin().isAfter(sesion.horaInicio()) || !Set.of("RESERVADO","POSPUESTO","CANCELADO","BLOQUEADO").contains(sesion.estadoDisponibilidad() == null?"":sesion.estadoDisponibilidad()))
                    throw incompleto("Sesion de agenda");
                SesionAgendaClientDto anterior = originales.putIfAbsent(sesion.id(), sesion);
                if (anterior != null && !anterior.equals(sesion)) throw incompleto("Identificador de sesion duplicado");
            }
            List<SesionAgendaClientDto> incluidas = sesiones.stream().filter(s -> fecha(s.fecha(), filtro))
                .filter(s -> filtro.getEspacioId() == null || filtro.getEspacioId().equals(s.espacioId())).toList();
            if (acotado(filtro) && incluidas.isEmpty()) continue;
            agendas.add(new AgendaClientDto(agenda.id(), agenda.eventoId(), agenda.espacioId(), agenda.fechaInicio(), agenda.fechaFin(),
                agenda.fechaInicioEfectiva(), agenda.fechaFinEfectiva(), agenda.horaInicio(), agenda.horaFin(), agenda.estadoDisponibilidad(),
                agenda.publicada(), agenda.inscripcionInicio(), agenda.inscripcionFin(), agenda.eliminado(), incluidas));
        }
        Set<Long> conAgenda = agendas.stream().map(AgendaClientDto::eventoId).collect(Collectors.toSet());
        List<EventoClientDto> eventos = permitidos.stream().filter(e -> !acotado(filtro) || conAgenda.contains(e.id())).toList();
        Set<Long> eventosIncluidos = eventos.stream().map(EventoClientDto::id).collect(Collectors.toSet());
        Set<Long> agendasIncluidas = agendas.stream().map(AgendaClientDto::id).collect(Collectors.toSet());
        List<InscripcionClientDto> inscripciones = incluirInscripciones && !eventosIncluidos.isEmpty()
            ? requerida(inscripcionClient.listar(filtro.getEventoId(), personaId, filtro.getEstadoInscripcion(), null, null, null),"Inscripciones").stream()
            .filter(i -> eventosIncluidos.contains(i.eventoId()))
            .filter(i -> personaId == null || personaId.equals(i.estudianteId()))
            .filter(i -> !acotado(filtro) || agendasIncluidas.contains(i.agendaId())).toList() : List.of();
        for (InscripcionClientDto i : inscripciones) if (i.id() == null || i.estudianteId() == null || i.fechaInscripcion() == null
            || i.eliminado() == null || Boolean.TRUE.equals(i.eliminado())
            || !Set.of("INSCRITO","CANCELADO","EN_LISTA_ESPERA").contains(i.estado() == null?"":i.estado())) throw incompleto("Inscripcion");
        Set<Long> sesionesIncluidas = agendas.stream().flatMap(a -> a.sesiones().stream()).map(SesionAgendaClientDto::id).collect(Collectors.toSet());
        List<AsistenciaClientDto> fuente = !incluirAsistencia || eventosIncluidos.isEmpty() ? List.of()
            : requerida(personaId != null && filtro.getEventoId() != null
            ? asistenciaClient.listarPorEventoYEstudiante(filtro.getEventoId(), personaId)
            : filtro.getEventoId() == null?asistenciaClient.listar():asistenciaClient.listarPorEvento(filtro.getEventoId()),"Asistencia");
        List<AsistenciaClientDto> asistencias = fuente.stream().filter(a -> eventosIncluidos.contains(a.idEvento()))
            .filter(a -> personaId == null || personaId.equals(a.idEstudiante()))
            .filter(a -> a.sesionId() != null && originales.containsKey(a.sesionId())
            ? sesionesIncluidas.contains(a.sesionId()) : fecha(a.fechaAsistencia(), filtro))
            .filter(a -> filtro.getEspacioId() == null || a.sesionId() != null || inscripciones.stream()
            .filter(i -> i.id().equals(a.idInscripcion())).anyMatch(i -> agendas.stream().filter(g -> g.id().equals(i.agendaId()))
            .anyMatch(g -> g.sesiones().stream().anyMatch(s -> Objects.equals(s.fecha(), a.fechaAsistencia()))))) .toList();
        for (AsistenciaClientDto a : asistencias) if (a.id() == null || a.idEstudiante() == null || a.idInscripcion() == null
            || a.fechaAsistencia() == null || a.estatus() == null) throw incompleto("Asistencia");
        return new Datos(eventos, agendas, inscripciones, new MetricasParticipacion(agendas, inscripciones, asistencias, ahora), ahora);
    }

    private boolean acotado(ReporteFiltroDto filtro) { return filtro.getFechaInicio() != null || filtro.getFechaFin() != null || filtro.getEspacioId() != null; }
    private boolean fecha(LocalDate fecha, ReporteFiltroDto filtro) {
        return fecha != null && (filtro.getFechaInicio() == null || !fecha.isBefore(filtro.getFechaInicio()))
            && (filtro.getFechaFin() == null || !fecha.isAfter(filtro.getFechaFin()));
    }
    private long contar(List<InscripcionClientDto> filas, String estado) { return filas.stream().filter(i -> estado.equals(i.estado())).count(); }
    private long personas(List<InscripcionClientDto> filas) { return filas.stream().map(InscripcionClientDto::estudianteId).distinct().count(); }
    private long estadoEvento(Datos datos, String estado) { return datos.eventos().stream().filter(e -> estado.equals(e.estado())).count(); }
    private double porcentajeCero(long n, long d) { return d == 0 ? 0 : Math.round(n*10000.0/d)/100.0; }
    private Map<Long, CategoriaClientDto> categorias() {
        return requerida(categoriaClient.listar(),"Categorias").stream()
            .peek(c -> { if (c.id() == null || c.nombre() == null) throw incompleto("Categorias"); })
            .collect(Collectors.toMap(CategoriaClientDto::id, c -> c, (a, b) -> { throw incompleto("Categoria duplicada"); }));
    }
    private String categoria(Map<Long, CategoriaClientDto> mapa, Long id) {
        CategoriaClientDto categoria = mapa.get(id);
        return categoria == null?"Categoria "+id+" (referencia historica no disponible)":categoria.nombre();
    }
    private <T> List<T> requerida(List<T> lista, String fuente) {
        if (lista == null || lista.stream().anyMatch(Objects::isNull)) throw incompleto(fuente);
        return lista;
    }
    private ResponseStatusException incompleto(String fuente) { return new ResponseStatusException(HttpStatus.BAD_GATEWAY, fuente+" devolvio datos incompletos o incompatibles"); }
}
