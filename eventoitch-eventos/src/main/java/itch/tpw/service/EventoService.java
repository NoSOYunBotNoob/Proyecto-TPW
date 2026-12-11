
package itch.tpw.service;
import itch.tpw.security.Identidad;

import java.util.List;

import itch.tpw.dto.client.EspacioClientDto;
import itch.tpw.dto.request.EventoRequestDto;
import itch.tpw.dto.request.EventoUpdateDto;
import itch.tpw.dto.request.CambioSedeDto;
import itch.tpw.dto.response.EventoResponseDto;
import itch.tpw.enums.EstadoEvento;

public interface EventoService {

    EventoResponseDto createEvento(EventoRequestDto dto);

    EventoResponseDto getEventoById(Long eventoId);

    List<EventoResponseDto> getAllEventos();

    // Buscar eventos activos por titulo
    List<EventoResponseDto> getEventosByTitulo(
            String titulo);

    //buscar eventos por nombre del espacio
    List<EventoResponseDto> getEventosByNombreEspacio(
            String nombreEspacio);

    //consultar detalles del espacio de un evento
    EspacioClientDto getEspacioByEventoId(
            Long eventoId);

    EventoResponseDto updateEvento(
            Long eventoId, EventoUpdateDto dto);

    EventoResponseDto actualizarEstado(Long eventoId, EstadoEvento estado);
    EventoResponseDto confirmarSede(Long eventoId,CambioSedeDto cambio);

    void deleteEvento(Long eventoId);

    boolean puedeGestionarEvento(Long eventoId);
    void validarOrganizadorSolicitado(Long organizadorId, boolean alta);
}
