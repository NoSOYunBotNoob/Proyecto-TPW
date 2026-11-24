package com.eventoitchagenda.repository;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.*;
@FeignClient(name="${microservicios.inscripciones.nombre:eventoitchInscripciones2}",url="${microservicios.inscripciones.url:}")
public interface InscripcionesAgenda {
 @GetMapping("/api/inscripciones/agendas/{agendaId}/activas")
 boolean tieneActivas(@PathVariable("agendaId") Long agendaId);
}

