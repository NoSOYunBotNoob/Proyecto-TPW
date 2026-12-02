package com.eventoitchagenda.controller;

import com.eventoitchagenda.dto.*;
import com.eventoitchagenda.service.AgendaService;
import java.time.LocalDate;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/interno/agenda")
@RequiredArgsConstructor
public class AgendaCoordinadaController {
    private final AgendaService service;
    @Value("${coordinacion.token:eventoitch-local-coordinacion}")
    private String token;

    private void autorizar(String recibido) {
        if (token.isBlank() || !java.security.MessageDigest.isEqual(
                token.getBytes(java.nio.charset.StandardCharsets.UTF_8),
                recibido.getBytes(java.nio.charset.StandardCharsets.UTF_8))) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Configure COORDINACION_TOKEN en ambos servicios");
        }
    }

    @PutMapping("/{id}")
    public AgendaDto actualizar(@RequestHeader("X-Coordinacion") String recibido,
            @PathVariable("id") Long id, @RequestBody AgendaDto dto) {
        autorizar(recibido);
        return service.actualizar(id,dto);
    }

    @PostMapping("/{id}/prever-ampliacion")
    public java.util.List<SesionAgendaRequestDto> preverAmpliacion(@RequestHeader("X-Coordinacion") String recibido,
            @PathVariable("id") Long id, @RequestBody AgendaDto dto) {
        autorizar(recibido);
        return service.preverAmpliacion(id, dto);
    }

    @DeleteMapping("/{id}")
    public void eliminar(@RequestHeader("X-Coordinacion") String recibido, @PathVariable("id") Long id) {
        autorizar(recibido);
        service.eliminar(id);
    }

    @PutMapping("/evento/{id}/cancelar")
    public void cancelarEvento(@RequestHeader("X-Coordinacion") String recibido, @PathVariable("id") Long id) {
        autorizar(recibido);
        service.cancelarPorEvento(id);
    }

    @PutMapping("/{id}/sesiones/{original}")
    public SesionAgendaDto reprogramar(@RequestHeader("X-Coordinacion") String recibido,
            @RequestHeader(value="X-Sin-Inscripciones",defaultValue="false") boolean sinInscripciones,
            @PathVariable("id") Long id, @PathVariable("original") String original,
            @RequestBody SesionAgendaRequestDto dto) {
        autorizar(recibido);
        return service.reprogramarVerificada(id,LocalDate.parse(original),dto,sinInscripciones);
    }

    @DeleteMapping("/{id}/sesiones/{original}")
    public void cancelarSesion(@RequestHeader("X-Coordinacion") String recibido,
            @PathVariable("id") Long id, @PathVariable("original") String original) {
        autorizar(recibido);
        service.cancelarSesion(id,LocalDate.parse(original));
    }
}
