
package itch.tpw.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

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
    @org.springframework.beans.factory.annotation.Autowired
    private itch.tpw.security.AccesoRecursos accesoSeguridad;

    private EventoService eventoService;
    private final itch.tpw.repository.EventoRepository repository;

    // Crear evento
    @PostMapping
    public ResponseEntity<EventoResponseDto> createEvento(
            @RequestBody EventoRequestDto dto) {
        accesoSeguridad.validarCuerpo(dto);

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

        return ResponseEntity.ok(accesoSeguridad.filtrar(
                eventoService.getAllEventos()));
    }

    // Buscar eventos por titulo
    @GetMapping("/buscar")
    public ResponseEntity<List<EventoResponseDto>> getEventosByTitulo(
            @RequestParam("titulo") String titulo) {

        return ResponseEntity.ok(accesoSeguridad.filtrar(
                eventoService.getEventosByTitulo(titulo)));
    }

    //buscar eventos por nombre del espacio
    @GetMapping("/buscar/espacio")
    public ResponseEntity<List<EventoResponseDto>>
            getEventosByNombreEspacio(
                    @RequestParam("nombre") String nombreEspacio) {

        return ResponseEntity.ok(accesoSeguridad.filtrar(
                eventoService.getEventosByNombreEspacio(
                        nombreEspacio)));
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
        accesoSeguridad.validarCuerpo(dto);

        return ResponseEntity.ok(
                eventoService.updateEvento(eventoId, dto));
    }

    @PutMapping("/{id}/estado")
    public EventoResponseDto actualizarEstado(@PathVariable("id") Long eventoId,
                                              @RequestBody CambioEstado cambio) {
        accesoSeguridad.validarCuerpo(cambio);
        return eventoService.actualizarEstado(eventoId, cambio.estado());
    }

    public record CambioEstado(itch.tpw.enums.EstadoEvento estado) {}

    @PutMapping("/{id}/sede")
    public EventoResponseDto confirmarSede(@PathVariable("id") Long id,
            @Valid @RequestBody CambioSedeDto cambio) {
        accesoSeguridad.validarCuerpo(cambio);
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
