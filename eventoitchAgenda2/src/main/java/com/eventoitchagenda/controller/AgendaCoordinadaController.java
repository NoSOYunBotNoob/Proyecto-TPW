package com.eventoitchagenda.controller;

import com.eventoitchagenda.dto.*;
import com.eventoitchagenda.service.AgendaService;
import java.time.LocalDate;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/interno/agenda")
@RequiredArgsConstructor
public class AgendaCoordinadaController {
    private final AgendaService service;

    @PutMapping("/{id}")
    public AgendaDto actualizar(@PathVariable("id") Long id, @RequestBody AgendaDto dto) {
        return service.actualizar(id,dto);
    }

    @PostMapping("/{id}/prever-ampliacion")
    public java.util.List<SesionAgendaRequestDto> preverAmpliacion(@PathVariable("id") Long id, @RequestBody AgendaDto dto) {
        return service.preverAmpliacion(id, dto);
    }

    @DeleteMapping("/{id}")
    public void eliminar(@PathVariable("id") Long id) {
        service.eliminar(id);
    }

    @PutMapping("/evento/{id}/cancelar")
    public void cancelarEvento(@PathVariable("id") Long id) {
        service.cancelarPorEvento(id);
    }

    @PutMapping("/{id}/sesiones/{original}")
    public SesionAgendaDto reprogramar(@PathVariable("id") Long id, @PathVariable("original") String original,
            @RequestBody SesionAgendaRequestDto dto) {
        return service.reprogramar(id,LocalDate.parse(original),dto);
    }

    @DeleteMapping("/{id}/sesiones/{original}")
    public void cancelarSesion(@PathVariable("id") Long id, @PathVariable("original") String original) {
        service.cancelarSesion(id,LocalDate.parse(original));
    }
}
