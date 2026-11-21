
package itch.tpw.mapper;

import itch.tpw.dto.request.EventoRequestDto;
import itch.tpw.dto.request.EventoUpdateDto;
import itch.tpw.dto.response.EventoResponseDto;
import itch.tpw.entity.Evento;
import itch.tpw.enums.EstadoEvento;

public class EventoMapper {

    public static EventoResponseDto mapToEventoResponseDto(
            Evento evento) {

        return new EventoResponseDto(
                evento.getId(),
                evento.getTitulo(),
                evento.getDescripcion(),
                evento.getCategoriaId(),
                evento.getEspacioId(),
                evento.getOrganizadorId(),
                evento.getCupoMaximo(),
                evento.getEsAlAireLibre(),
                evento.getEstado(),
                evento.getEstatus()
        );
    }

    public static Evento mapToEvento(
            EventoRequestDto dto) {

        return new Evento(
                null,
                dto.getTitulo(),
                dto.getDescripcion(),
                dto.getCategoriaId(),
                dto.getEspacioId(),
                dto.getOrganizadorId(),
                dto.getCupoMaximo(),
                dto.getEsAlAireLibre(),
                EstadoEvento.PROGRAMADO,
                true
        );
    }

    public static void updateEvento(
            Evento evento,
            EventoUpdateDto dto) {

        evento.setTitulo(dto.getTitulo());
        evento.setDescripcion(dto.getDescripcion());
        evento.setCategoriaId(dto.getCategoriaId());
        evento.setEspacioId(dto.getEspacioId());
        evento.setOrganizadorId(dto.getOrganizadorId());
        evento.setCupoMaximo(dto.getCupoMaximo());
        evento.setEsAlAireLibre(dto.getEsAlAireLibre());
        evento.setEstado(dto.getEstado());
    }
}
