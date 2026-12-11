package com.eventoitchagenda.repository;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.*;
@FeignClient(name="eventoitchInscripciones2")
public interface InscripcionesAgenda {
 @GetMapping("/api/inscripciones/agendas/{agendaId}/activas")
 boolean tieneActivas(@PathVariable("agendaId") Long agendaId);
}

