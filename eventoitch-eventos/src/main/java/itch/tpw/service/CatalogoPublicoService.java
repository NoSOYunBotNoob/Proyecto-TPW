package itch.tpw.service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;
import itch.tpw.client.CategoriaClient;
import itch.tpw.client.EspacioClient;
import itch.tpw.client.ProgramacionPublicableClient;
import itch.tpw.dto.client.CategoriaClientDto;
import itch.tpw.dto.client.EspacioClientDto;
import itch.tpw.dto.response.EventoPublicoDto;
import itch.tpw.entity.Evento;
import itch.tpw.enums.EstadoEvento;
import itch.tpw.repository.EventoRepository;
import feign.FeignException;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
    public class CatalogoPublicoService {
    private final EventoRepository eventos;
    private final ProgramacionPublicableClient programacion;
    private final CategoriaClient categorias;
    private final EspacioClient espacios;
    private static final ZoneId ZONA = ZoneId.of("America/Mexico_City");

    public EventoPublicoDto.Pagina listar(String nombre, LocalDate desde, LocalDate hasta, int page, int size, String orden) {
        if (page < 0 || size < 1 || size > 100 || nombre != null && nombre.length() > 150
            || desde != null && hasta != null && desde.isAfter(hasta))
            throw error(HttpStatus.BAD_REQUEST,"Filtros o paginacion invalidos");
        Comparator<EventoPublicoDto> comparador = switch (orden) {
            case "fecha_asc" -> Comparator.comparing(EventoPublicoDto::proximaSesion);
            case "fecha_desc" -> Comparator.comparing(EventoPublicoDto::proximaSesion).reversed();
            case "nombre_asc" -> Comparator.comparing(EventoPublicoDto::titulo, String.CASE_INSENSITIVE_ORDER);
            default -> throw error(HttpStatus.BAD_REQUEST,"orden debe ser fecha_asc, fecha_desc o nombre_asc");
        };
        List<EventoPublicoDto> publicos = seleccionar(null, nombre, desde, hasta).stream()
            .sorted(comparador.thenComparing(EventoPublicoDto::id)).toList();
        long inicio = (long)page * size;
        return new EventoPublicoDto.Pagina(publicos.stream().skip(inicio).limit(size).toList(), page, size, publicos.size(), ZONA.getId());
    }

    public EventoPublicoDto obtener(Long id) {
        if (id == null || id <= 0) throw error(HttpStatus.BAD_REQUEST,"ID debe ser positivo");
        return seleccionar(id, null, null, null).stream().findFirst()
            .orElseThrow(() -> error(HttpStatus.NOT_FOUND,"Evento no disponible en el catalogo publico"));
    }

    private List<EventoPublicoDto> seleccionar(Long id, String nombre, LocalDate desde, LocalDate hasta) {
        List<Evento> candidatos = eventos.findByEstatusTrue().stream()
            .filter(e -> id == null || id.equals(e.getId()))
            .filter(e -> e.getEstado() != null && e.getEstado() != EstadoEvento.CANCELADO && e.getEstado() != EstadoEvento.FINALIZADO)
            .filter(e -> nombre == null || nombre.isBlank() || e.getTitulo().toLowerCase(java.util.Locale.ROOT)
            .contains(nombre.strip().toLowerCase(java.util.Locale.ROOT))).toList();
        if (candidatos.isEmpty()) return List.of();
        try {
            LocalDateTime ahora = LocalDateTime.now(ZONA);
            Map<Long, List<ProgramacionPublicableClient.Agenda>> porEvento = requerida(programacion.listar(id),"Agenda").stream()
                .peek(this::validarAgenda).collect(Collectors.groupingBy(ProgramacionPublicableClient.Agenda::eventoId));
            Map<Long, CategoriaClientDto> categoriasPorId = requerida(categorias.listar(),"Categorias").stream()
                .peek(c -> { if (c.getId() == null || c.getNombre() == null) throw error(HttpStatus.BAD_GATEWAY,"Categoria publica incompleta"); })
                .collect(Collectors.toMap(CategoriaClientDto::getId, c -> c, (a, b) -> { throw error(HttpStatus.BAD_GATEWAY,"Categoria duplicada"); }));
            Map<Long, EspacioClientDto> espaciosPorId = requerida(espacios.listar(),"Espacios").stream()
                .peek(e -> { if (e.getId() == null || e.getNombre() == null) throw error(HttpStatus.BAD_GATEWAY,"Sede publica incompleta"); })
                .collect(Collectors.toMap(EspacioClientDto::getId, e -> e, (a, b) -> { throw error(HttpStatus.BAD_GATEWAY,"Sede duplicada"); }));
            return candidatos.stream().map(e -> publicar(e, porEvento.getOrDefault(e.getId(), List.of()),
                categoriasPorId, espaciosPorId, ahora, desde, hasta)).filter(Objects::nonNull).toList();
        } catch (FeignException ex) {
            throw error(HttpStatus.SERVICE_UNAVAILABLE,"No fue posible obtener el catalogo completo de programacion o sedes");
        }
    }

    private EventoPublicoDto publicar(Evento evento, List<ProgramacionPublicableClient.Agenda> agendas,
        Map<Long, CategoriaClientDto> categoriasPorId, Map<Long, EspacioClientDto> espaciosPorId,
        LocalDateTime ahora, LocalDate desde, LocalDate hasta) {
        List<ProgramacionPublicableClient.Agenda> vigentes = agendas.stream()
            .filter(a -> a.sesiones().stream().anyMatch(s -> vigente(s, ahora, null, null))).toList();
        // El rango busca sesiones elegibles; no hace publicable una actividad ya pasada.
        if (vigentes.stream().flatMap(a -> a.sesiones().stream()).noneMatch(s -> vigente(s, ahora, desde, hasta))) return null;
        CategoriaClientDto categoria = categoriasPorId.get(evento.getCategoriaId());
        if (categoria == null || categoria.getNombre() == null) throw error(HttpStatus.BAD_GATEWAY,"Categoria publica no disponible");
        List<EventoPublicoDto.Agenda> publicas = vigentes.stream().map(a -> {
            EspacioClientDto sede = espaciosPorId.get(a.espacioId());
            boolean abierta = "RESERVADO".equals(a.estado()) && a.inscripcionInicio() != null && a.inscripcionFin() != null
                && !ahora.isBefore(a.inscripcionInicio()) && ahora.isBefore(a.inscripcionFin())
                && sede != null && Boolean.TRUE.equals(sede.getEstatus()) && "DISPONIBLE".equals(sede.getEstado())
                && a.sesiones().stream().anyMatch(s -> "RESERVADO".equals(s.estado()) && vigente(s, ahora, null, null));
            return new EventoPublicoDto.Agenda(a.id(), a.estado(), a.inscripcionInicio(), a.inscripcionFin(), abierta,
                a.sesiones().stream().sorted(Comparator.comparing(ProgramacionPublicableClient.Sesion::fecha)
                .thenComparing(ProgramacionPublicableClient.Sesion::horaInicio).thenComparing(ProgramacionPublicableClient.Sesion::id))
                .map(s -> new EventoPublicoDto.Sesion(s.id(), s.fecha(), s.horaInicio(), s.horaFin(), s.estado(),
                sede(s.espacioId(), espaciosPorId))).toList());
        }).toList();
        LocalDateTime proxima = vigentes.stream().flatMap(a -> a.sesiones().stream()).filter(s -> vigente(s, ahora, desde, hasta))
            .map(s -> s.fecha().atTime(s.horaInicio())).min(Comparator.naturalOrder()).orElseThrow();
        return new EventoPublicoDto(evento.getId(), evento.getTitulo(), evento.getDescripcion(), evento.getCategoriaId(),
            categoria.getNombre(), sede(evento.getEspacioId(), espaciosPorId), evento.getEstado().name(), proxima, publicas);
    }

    private boolean vigente(ProgramacionPublicableClient.Sesion sesion, LocalDateTime ahora, LocalDate desde, LocalDate hasta) {
        return ("RESERVADO".equals(sesion.estado()) || "POSPUESTO".equals(sesion.estado()))
            && sesion.fecha().atTime(sesion.horaFin()).isAfter(ahora)
            && (desde == null || !sesion.fecha().isBefore(desde)) && (hasta == null || !sesion.fecha().isAfter(hasta));
    }
    private EventoPublicoDto.Sede sede(Long id, Map<Long, EspacioClientDto> mapa) {
        EspacioClientDto espacio = mapa.get(id);
        if (espacio == null || espacio.getNombre() == null) throw error(HttpStatus.BAD_GATEWAY,"Sede publica no disponible");
        return new EventoPublicoDto.Sede(id, espacio.getNombre(), espacio.getUbicacionFisica());
    }
    private void validarAgenda(ProgramacionPublicableClient.Agenda agenda) {
        if (agenda.id() == null || agenda.eventoId() == null || agenda.espacioId() == null
            || !("RESERVADO".equals(agenda.estado()) || "POSPUESTO".equals(agenda.estado())))
            throw error(HttpStatus.BAD_GATEWAY,"Programacion publica incompleta");
        for (ProgramacionPublicableClient.Sesion sesion : requerida(agenda.sesiones(),"Sesiones"))
            if (sesion.id() == null || sesion.espacioId() == null || sesion.fecha() == null || sesion.horaInicio() == null
            || sesion.horaFin() == null || !sesion.horaFin().isAfter(sesion.horaInicio())
            || !java.util.Set.of("RESERVADO","POSPUESTO","CANCELADO","BLOQUEADO").contains(sesion.estado() == null?"":sesion.estado()))
            throw error(HttpStatus.BAD_GATEWAY,"Sesion publica incompleta");
    }
    private <T> List<T> requerida(List<T> lista, String fuente) {
        if (lista == null || lista.stream().anyMatch(Objects::isNull)) throw error(HttpStatus.BAD_GATEWAY, fuente+" devolvio datos incompletos");
        return lista;
    }
    private ResponseStatusException error(HttpStatus status, String mensaje) { return new ResponseStatusException(status, mensaje); }
}
