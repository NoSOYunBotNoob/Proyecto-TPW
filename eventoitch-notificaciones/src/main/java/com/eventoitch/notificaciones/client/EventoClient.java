package com.eventoitch.notificaciones.client;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
@FeignClient(name = "eventoitch-eventos", contextId = "accesoEvento")
public interface EventoClient {
    @GetMapping("/api/evento/{id}")
    AccesoEvento accesoEvento(@PathVariable("id") Long id);
    @com.fasterxml.jackson.annotation.JsonIgnoreProperties(ignoreUnknown = true)
    record AccesoEvento(Long id, Long organizadorId) {}
}
