
package itch.tpw.service.implement;
import itch.tpw.security.Identidad;

import java.util.List;
import itch.tpw.repository.UsuarioConsultaRepository;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import feign.FeignException;
import itch.tpw.client.CategoriaClient;
import itch.tpw.client.AgendaClient;
import itch.tpw.client.EspacioClient;
import itch.tpw.dto.client.CategoriaClientDto;
import itch.tpw.dto.client.EspacioClientDto;
import itch.tpw.dto.request.EventoRequestDto;
import itch.tpw.dto.request.EventoUpdateDto;
import itch.tpw.dto.request.CambioSedeDto;
import itch.tpw.dto.response.EventoResponseDto;
import itch.tpw.entity.Evento;
import itch.tpw.enums.EstadoEvento;
import itch.tpw.mapper.EventoMapper;
import itch.tpw.repository.EventoRepository;
import itch.tpw.service.EventoService;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class EventoServiceImplement implements EventoService {

    private final EventoRepository eventoRepository;
    private final CategoriaClient categoriaClient;
    private final AgendaClient agendaClient;
    private final EspacioClient espacioClient;
    private final UsuarioConsultaRepository usuarioConsultaRepository;

@Override
public EventoResponseDto createEvento(EventoRequestDto dto) {

    // Validamos todos los datos 
    validarEvento(
            dto.getTitulo(),
            dto.getDescripcion(),
            dto.getCategoriaId(),
            dto.getEspacioId(),
            dto.getOrganizadorId(),
            dto.getCupoMaximo(),
            dto.getEsAlAireLibre());

    validarOrganizador(dto.getOrganizadorId());

    String titulo = dto.getTitulo().trim();

    // buscamos que no tengan mismo nombre
    Evento eventoExistente = eventoRepository
            .findByTituloIgnoreCase(titulo)
            .orElse(null);

    if (eventoExistente != null) {

        // Si esta activo no se guarda
        if (Boolean.TRUE.equals(eventoExistente.getEstatus())) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "El evento ya existe y está activo");
        }

        // Si esta inactivo se actualiza
        eventoExistente.setTitulo(titulo);
        eventoExistente.setDescripcion(dto.getDescripcion());
        eventoExistente.setCategoriaId(dto.getCategoriaId());
        eventoExistente.setEspacioId(dto.getEspacioId());
        eventoExistente.setOrganizadorId(dto.getOrganizadorId());
        eventoExistente.setCupoMaximo(dto.getCupoMaximo());
        eventoExistente.setEsAlAireLibre(dto.getEsAlAireLibre());

        eventoExistente.setEstado(EstadoEvento.PROGRAMADO);
        eventoExistente.setEstatus(true);

        Evento eventoReactivado =
                eventoRepository.save(eventoExistente);

        return EventoMapper.mapToEventoResponseDto(
                eventoReactivado);
    }

    //Se crea un nuevo registrooo
    Evento evento = EventoMapper.mapToEvento(dto);

    evento.setTitulo(titulo);
    evento.setEstatus(true);

    Evento saveEvento = eventoRepository.save(evento);

    return EventoMapper.mapToEventoResponseDto(saveEvento);
}


    @Override
    public EventoResponseDto getEventoById(Long eventoId) {

        Evento evento = buscarEventoActivo(eventoId);

        return EventoMapper.mapToEventoResponseDto(evento);
    }

    @Override
    public List<EventoResponseDto> getAllEventos() {

        return eventoRepository.findByEstatusTrue()
                .stream()
                .map(EventoMapper::mapToEventoResponseDto)
                .toList();
    }
    

	@Override
	public List<EventoResponseDto> getEventosByTitulo(
	        String titulo) {
	
	    if (titulo == null || titulo.isBlank()) {
	        throw new ResponseStatusException(
	                HttpStatus.BAD_REQUEST,
	                "El título de búsqueda es obligatorio");
	    }
	
	    List<Evento> eventos = eventoRepository
	            .findByTituloContainingIgnoreCaseAndEstatusTrue(
	                    titulo.trim());
	
	    return eventos.stream()
	            .map(EventoMapper::mapToEventoResponseDto)
	            .toList();
	}

	 //buscar eventos por nombre del espacio
    @Override
    public List<EventoResponseDto> getEventosByNombreEspacio(
            String nombreEspacio) {

        if (nombreEspacio == null || nombreEspacio.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "El nombre del espacio es obligatorio");
        }

        List<EspacioClientDto> espacios;

        try {
            
            espacios = espacioClient.getEspaciosByNombre(
                    nombreEspacio.trim());

        } catch (FeignException e) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "Error al buscar espacios en MicroServicioEspacios",
                    e);
        }
        
        	// no hay eventos
        if (espacios == null || espacios.isEmpty()) {
            return List.of();
        }

        // Obtener los ID de todos loa espacios
        List<Long> espacioIds = espacios.stream()
                .filter(espacio -> espacio != null
                        && espacio.getId() != null)
                .map(EspacioClientDto::getId)
                .distinct()
                .toList();

        if (espacioIds.isEmpty()) {
            return List.of();
        }

        // Buscar eventos 
        return eventoRepository
                .findByEspacioIdInAndEstatusTrue(espacioIds)
                .stream()
                .map(EventoMapper::mapToEventoResponseDto)
                .toList();
    }

    //consultar detalles
    @Override
    public EspacioClientDto getEspacioByEventoId(
            Long eventoId) {

        // El evento existe y activo
        Evento evento = buscarEventoActivo(eventoId);

        EspacioClientDto espacio;

        try {
            // Consultar el espacio 
            espacio = espacioClient.getEspacioById(
                    evento.getEspacioId());

        } catch (FeignException.NotFound e) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "El espacio asignado al evento no existe "
                    + "o está inactivo",
                    e);

        } catch (FeignException e) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "Error al consultar los detalles del espacio",
                    e);
        }

        if (espacio == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "MicroServicioEspacios no devolvió información");
        }

        return espacio;
    }

    @Override
    @Transactional
    public EventoResponseDto updateEvento(Long eventoId, EventoUpdateDto dto) {
        Evento evento = bloquearEventoActivo(eventoId);

        if (!java.util.Objects.equals(evento.getEspacioId(),dto.getEspacioId())) {
            try {
                var agendas=agendaClient.agendas(eventoId);
                if (agendas==null || agendas.stream().anyMatch(a -> a==null || a.estadoDisponibilidad()==null))
                    throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,"Agenda no confirmo la programacion");
                if (agendas.stream().anyMatch(a -> !"CANCELADO".equals(a.estadoDisponibilidad())))
                    throw new ResponseStatusException(HttpStatus.CONFLICT,
                        "Para cambiar la sede con programacion use PUT /api/agenda/evento/{idEvento}/sede");
            } catch (FeignException ex) {
                throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,"No se pudo verificar Agenda",ex);
            }
        }

        validarEvento(
                dto.getTitulo(),
                dto.getDescripcion(),
                dto.getCategoriaId(),
                dto.getEspacioId(),
                dto.getOrganizadorId(),
                dto.getCupoMaximo(),
                dto.getEsAlAireLibre());

        validarOrganizador(dto.getOrganizadorId());

        if (dto.getEstado() == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "El estado del evento es obligatorio");
        }

        EventoMapper.updateEvento(evento, dto);

        Evento actualizado = guardarEstado(evento);

        return EventoMapper.mapToEventoResponseDto(actualizado);
    }

    @Override
    @Transactional
    public EventoResponseDto actualizarEstado(Long eventoId, EstadoEvento estado) {
        if (estado == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El estado del evento es obligatorio");
        }
        Evento evento = bloquearEventoActivo(eventoId);
        evento.setEstado(estado);
        return EventoMapper.mapToEventoResponseDto(guardarEstado(evento));
    }

    @Override
    @Transactional
    public EventoResponseDto confirmarSede(Long eventoId,CambioSedeDto cambio) {
        if (cambio==null || cambio.espacioId()==null || cambio.espacioId()<=0
                || cambio.espacioAnteriorId()==null || cambio.espacioAnteriorId()<=0)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Espacios de confirmacion invalidos");
        Evento evento=bloquearEventoActivo(eventoId);
        // Repetir una confirmacion no revierte decisiones posteriores de estado.
        if (cambio.espacioId().equals(evento.getEspacioId()))
            return EventoMapper.mapToEventoResponseDto(evento);
        if (!cambio.espacioAnteriorId().equals(evento.getEspacioId()))
            throw new ResponseStatusException(HttpStatus.CONFLICT,"La sede de Eventos cambio; revise el traslado pendiente");
        if (evento.getEstado()==EstadoEvento.CANCELADO || evento.getEstado()==EstadoEvento.FINALIZADO)
            throw new ResponseStatusException(HttpStatus.CONFLICT,"Un evento cerrado no admite traslado de sede");
        EspacioClientDto espacio;
        try {
            espacio=espacioClient.getEspacioById(cambio.espacioId());
        } catch (FeignException ex) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,"No se pudo confirmar el nuevo espacio",ex);
        }
        if (espacio==null || !cambio.espacioId().equals(espacio.getId()) || espacio.getCapacidad()==null
                || espacio.getEsAlAireLibre()==null || espacio.getEstatus()==null || espacio.getEstado()==null)
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,"Contrato de Espacios incompleto");
        if (!Boolean.TRUE.equals(espacio.getEstatus()) || !"DISPONIBLE".equals(espacio.getEstado())
                || evento.getCupoMaximo()>espacio.getCapacidad())
            throw new ResponseStatusException(HttpStatus.CONFLICT,"El espacio no esta disponible o no admite el cupo del evento");
        evento.setEspacioId(cambio.espacioId());
        evento.setEsAlAireLibre(espacio.getEsAlAireLibre());
        evento.setEstado(EstadoEvento.CAMBIO_UBICACION);
        return EventoMapper.mapToEventoResponseDto(guardarEstado(evento));
    }

    @Override
    @Transactional
    public void deleteEvento(Long eventoId) {
        Evento evento = bloquearEventoActivo(eventoId);
        evento.setEstatus(false);
        guardarEstado(evento);
    }

    private Evento guardarEstado(Evento evento) {
        return eventoRepository.saveAndFlush(evento);
    }

    private Evento bloquearEventoActivo(Long id) {
        return eventoRepository.bloquear(id)
            .filter(evento -> Boolean.TRUE.equals(evento.getEstatus()))
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Evento activo inexistente"));
    }

    private Evento buscarEventoActivo(Long eventoId) {

        Evento evento = eventoRepository.findById(eventoId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "El evento no existe con el id " + eventoId));

        if (!Boolean.TRUE.equals(evento.getEstatus())) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "El evento se encuentra inactivo");
        }

        return evento;
    }
    

    private void validarEvento(
            String titulo,
            String descripcion,
            Long categoriaId,
            Long espacioId,
            Long organizadorId,
            Integer cupoMaximo,
            Boolean esAlAireLibre) {

        if (titulo == null || titulo.isBlank()
                || descripcion == null || descripcion.isBlank()
                || categoriaId == null
                || espacioId == null
                || organizadorId == null
                || organizadorId <= 0
                || cupoMaximo == null
                || esAlAireLibre == null) {

            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Faltan datos obligatorios del evento");
        }

        if (cupoMaximo <= 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "El cupo máximo debe ser mayor que cero");
        }

        // buscar la categoria
        CategoriaClientDto categoria;

        try {
            categoria = categoriaClient.getCategoriaById(categoriaId);
        } catch (FeignException.NotFound e) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "La categoría no existe o está inactiva");
        } catch (FeignException e) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "Error al consultar Categorías");
        }

        if (categoria == null
                || !Boolean.TRUE.equals(categoria.getEstatus())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "La categoría no está activa");
        }

        //Espacios
        EspacioClientDto espacio;

        try {
            espacio = espacioClient.getEspacioById(espacioId);
        } catch (FeignException.NotFound e) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "El espacio no existe o está inactivo");
        } catch (FeignException e) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "Error al consultar Espacios");
        }

        if (espacio == null
                || !Boolean.TRUE.equals(espacio.getEstatus())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "El espacio no está activo");
        }

        if (!"DISPONIBLE".equals(espacio.getEstado())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "El espacio no está disponible");
        }

        if (espacio.getCapacidad() == null
                || cupoMaximo > espacio.getCapacidad()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "El cupo supera la capacidad del espacio");
        }

        if (!esAlAireLibre.equals(espacio.getEsAlAireLibre())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "esAlAireLibre no coincide con el espacio");
        }
    }
    

	private void validarOrganizador(Long organizadorId) {
	
	    if (organizadorId == null) {
	        throw new ResponseStatusException(
	                HttpStatus.BAD_REQUEST,
	                "El organizador es obligatorio");
	    }
	
	    boolean valido = usuarioConsultaRepository
	            .existeOrganizadorActivo(organizadorId);
	
	    if (!valido) {
	        throw new ResponseStatusException(
	                HttpStatus.BAD_REQUEST,
	                "El organizador no existe, está inactivo "
	                + "o no tiene un tipo organizador elegible");
	    }
	}



    public boolean puedeGestionarEvento(Long eventoId) {
        if (Identidad.administrador()) { return true; }
        if (!Identidad.organizador() || eventoId == null) { return false; }
        return eventoRepository.findById(eventoId)
                .map(evento -> Identidad.usuarioId().equals(evento.getOrganizadorId())).orElse(false);
    }

    public void validarOrganizadorSolicitado(Long organizadorId, boolean alta) {
        if (Identidad.interno() || Identidad.administrador()) { return; }
        if ((alta && organizadorId == null)
                || (organizadorId != null && !Identidad.usuarioId().equals(organizadorId))) {
            throw new org.springframework.security.access.AccessDeniedException("El organizador debe ser el solicitante");
        }
    }

}
