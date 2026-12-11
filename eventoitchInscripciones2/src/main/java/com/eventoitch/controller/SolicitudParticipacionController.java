package com.eventoitch.controller;

import java.util.List;
import com.eventoitch.dto.SolicitudParticipacionDto;
import com.eventoitch.entity.EstadoSolicitudParticipacion;
import com.eventoitch.service.SolicitudParticipacionService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/inscripciones/solicitudes-participacion")
@RequiredArgsConstructor
public class SolicitudParticipacionController {
    private final SolicitudParticipacionService servicio;
    public record Alta(@NotNull @Positive Long agendaId) {}
    public record Decision(@NotNull Boolean aprobar, @Size(max = 500) String motivo) {}

    @PostMapping
    public SolicitudParticipacionDto crear(@Valid @RequestBody Alta alta) { return servicio.crear(alta.agendaId()); }
    @GetMapping("/me")
    public List<SolicitudParticipacionDto> propias(@RequestParam(defaultValue="0") int page,
            @RequestParam(defaultValue="25") int size) { return servicio.propias(page,size); }
    @GetMapping("/evento/{eventoId}")
    public List<SolicitudParticipacionDto> evento(@PathVariable Long eventoId,
            @RequestParam(required=false) EstadoSolicitudParticipacion estado,
            @RequestParam(defaultValue="0") int page, @RequestParam(defaultValue="25") int size) {
        return servicio.porEvento(eventoId,estado,page,size);
    }
    @GetMapping("/{id}")
    public SolicitudParticipacionDto obtener(@PathVariable Long id) { return servicio.obtener(id); }
    @PutMapping("/{id}/cancelar")
    public SolicitudParticipacionDto cancelar(@PathVariable Long id) { return servicio.cancelar(id); }
    @PutMapping("/{id}/decision")
    public SolicitudParticipacionDto resolver(@PathVariable Long id, @Valid @RequestBody Decision decision) {
        return servicio.resolver(id,decision.aprobar(),decision.motivo());
    }
}
