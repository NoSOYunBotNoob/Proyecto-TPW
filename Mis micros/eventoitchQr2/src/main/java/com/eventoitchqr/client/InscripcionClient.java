package com.eventoitchqr.client;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.*;

@FeignClient(name = "${microservicios.inscripciones.nombre:eventoitchInscripciones2}",
             url = "${microservicios.inscripciones.url:}")
public interface InscripcionClient {
    @GetMapping("${microservicios.inscripciones.endpoint:/api/inscripciones}/{id}")
    Inscripcion obtener(@PathVariable("id") Long id);

    @GetMapping("${microservicios.inscripciones.endpoint:/api/inscripciones}/buscar")
    Inscripcion buscar(@RequestParam("eventoId")Long eventoId,@RequestParam("estudianteId")Long estudianteId,
                       @RequestParam("agendaId")Long agendaId);
    /** Contrato de lectura existente en nuestro microservicio Inscripciones. */
    @JsonIgnoreProperties(ignoreUnknown = true)
    record Inscripcion(Long id,Long eventoId,Long estudianteId,String estado,Boolean eliminado,Long agendaId) {}
}
