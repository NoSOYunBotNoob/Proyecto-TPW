package com.eventoitchagenda.client;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.util.List;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.*;
@FeignClient(name="${microservicios.inscripciones.nombre:eventoitchInscripciones2}",contextId="audienciaAgenda",
    url="${microservicios.inscripciones.url:}")
public interface AudienciaClient {
    @GetMapping("/api/inscripciones")
    List<Inscripcion> listar(@RequestParam("agendaId") Long agendaId);
    @JsonIgnoreProperties(ignoreUnknown=true)
    record Inscripcion(Long estudianteId,String estado,Boolean eliminado) {}
}

