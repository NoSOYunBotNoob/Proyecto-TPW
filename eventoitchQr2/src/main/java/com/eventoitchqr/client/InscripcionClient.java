package com.eventoitchqr.client;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

@FeignClient(name="eventoitchInscripciones2")
public interface InscripcionClient {
    @GetMapping("${microservicios.inscripciones.endpoint:/api/inscripciones}/{id}")
    Inscripcion obtener(@PathVariable("id") Long id);

    @GetMapping("${microservicios.inscripciones.endpoint:/api/inscripciones}/buscar")
    Inscripcion buscar(@RequestParam("eventoId")Long eventoId,@RequestParam("estudianteId")Long estudianteId,
                       @RequestParam("agendaId")Long agendaId);
    /** Contrato de lectura existente en nuestro microservicio Inscripciones. */
    @JsonIgnoreProperties(ignoreUnknown = true)
    record Inscripcion(Long id,Long eventoId,Long estudianteId,String estado,Boolean eliminado,Long agendaId) {}

    @org.springframework.web.bind.annotation.GetMapping("/api/inscripciones")
    java.util.List<Inscripcion> listarParticipacion(@org.springframework.web.bind.annotation.RequestParam("eventoId") Long eventoId,
            @org.springframework.web.bind.annotation.RequestParam("estudianteId") Long estudianteId);
}
