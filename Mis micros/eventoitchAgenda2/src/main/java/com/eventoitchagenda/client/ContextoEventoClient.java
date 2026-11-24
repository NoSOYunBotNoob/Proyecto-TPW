package com.eventoitchagenda.client;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.*;
@FeignClient(name="${microservicios.eventos.nombre:eventoitch-eventos}",contextId="contextoEvento",
    url="${microservicios.eventos.url:}")
public interface ContextoEventoClient {
    @GetMapping("/api/evento/{id}/historial")
    Evento historial(@PathVariable("id") Long id);
    @JsonIgnoreProperties(ignoreUnknown=true)
    record Evento(Long id,String titulo,Long organizadorId,Long espacioId,Boolean esAlAireLibre,Boolean estatus,String estado) {}
}

