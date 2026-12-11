
package itch.tpw.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import itch.tpw.dto.client.EspacioClientDto;
import itch.tpw.dto.request.EventoRequestDto;
import itch.tpw.dto.request.EventoUpdateDto;
import itch.tpw.dto.request.CambioSedeDto;
import jakarta.validation.Valid;
import itch.tpw.dto.response.EventoResponseDto;
import itch.tpw.service.EventoService;
import lombok.AllArgsConstructor;

@RestController
@AllArgsConstructor
@RequestMapping("/api/evento")
public class EventoController {

    private EventoService eventoService;
    private final itch.tpw.repository.EventoRepository repository;

    // Crear evento
    @PostMapping
    public ResponseEntity<EventoResponseDto> createEvento(
            @RequestBody EventoRequestDto dto) {
        eventoService.validarOrganizadorSolicitado(dto.getOrganizadorId(), true);

        EventoResponseDto guardado =
                eventoService.createEvento(dto);

        return new ResponseEntity<>(
                guardado, HttpStatus.CREATED);
    }

    // Buscar evento por ID
    @GetMapping("/{id}")
    public ResponseEntity<EventoResponseDto> getEventoById(
            @PathVariable("id") Long eventoId) {

        return ResponseEntity.ok(
                eventoService.getEventoById(eventoId));
    }

    @GetMapping("/{id}/historial")
    public EventoResponseDto historial(@PathVariable("id") Long id) {
        var evento=repository.findById(id).orElseThrow(() ->
            new org.springframework.web.server.ResponseStatusException(HttpStatus.NOT_FOUND,"Evento inexistente"));
        return itch.tpw.mapper.EventoMapper.mapToEventoResponseDto(evento);
    }

    // Listar eventos activos
    @GetMapping
    public ResponseEntity<List<EventoResponseDto>> getAllEventos() {

        return ResponseEntity.ok(eventoService.getAllEventos());
    }

    // Buscar eventos por titulo
    @GetMapping("/buscar")
    public ResponseEntity<List<EventoResponseDto>> getEventosByTitulo(
            @RequestParam("titulo") String titulo) {

        return ResponseEntity.ok(eventoService.getEventosByTitulo(titulo));
    }

    //buscar eventos por nombre del espacio
    @GetMapping("/buscar/espacio")
    public ResponseEntity<List<EventoResponseDto>>
            getEventosByNombreEspacio(
                    @RequestParam("nombre") String nombreEspacio) {

        return ResponseEntity.ok(eventoService.getEventosByNombreEspacio(
                        nombreEspacio));
    }

    //consultar el detalle del lugar de un evento
    @GetMapping("/{id}/espacio")
    public ResponseEntity<EspacioClientDto> getEspacioByEventoId(
            @PathVariable("id") Long eventoId) {

        return ResponseEntity.ok(
                eventoService.getEspacioByEventoId(eventoId));
    }

    // Actualizar evento
    @PutMapping("/{id}")
    public ResponseEntity<EventoResponseDto> updateEvento(
            @PathVariable("id") Long eventoId,
            @RequestBody EventoUpdateDto dto) {
        eventoService.validarOrganizadorSolicitado(dto.getOrganizadorId(), false);

        return ResponseEntity.ok(
                eventoService.updateEvento(eventoId, dto));
    }

    @PutMapping("/{id}/estado")
    public EventoResponseDto actualizarEstado(@PathVariable("id") Long eventoId,
                                              @RequestBody CambioEstado cambio) {
        return eventoService.actualizarEstado(eventoId, cambio.estado());
    }

    public record CambioEstado(itch.tpw.enums.EstadoEvento estado) {}

    @PutMapping("/{id}/sede")
    public EventoResponseDto confirmarSede(@PathVariable("id") Long id,
            @Valid @RequestBody CambioSedeDto cambio) {
        return eventoService.confirmarSede(id,cambio);
    }

    // Desactivar evento
    @DeleteMapping("/{id}")
    public ResponseEntity<String> deleteEvento(
            @PathVariable("id") Long eventoId) {

        eventoService.deleteEvento(eventoId);

        return ResponseEntity.ok(
                "Evento desactivado correctamente con el id "
                + eventoId);
    }
}
