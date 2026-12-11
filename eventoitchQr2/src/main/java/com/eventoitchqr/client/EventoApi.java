package com.eventoitchqr.client;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
@FeignClient(name="eventoitch-eventos")
public interface EventoApi {
    @GetMapping("/api/evento/{id}") Respuesta obtener(@PathVariable("id") Long id);
    @JsonIgnoreProperties(ignoreUnknown = true)
    record Respuesta(Long id, Long espacioId, Boolean estatus, String estado, Integer cupoMaximo) {}

    @org.springframework.web.bind.annotation.GetMapping("/api/evento/{id}")
    AccesoEvento accesoEvento(@org.springframework.web.bind.annotation.PathVariable("id") Long id);
    @com.fasterxml.jackson.annotation.JsonIgnoreProperties(ignoreUnknown = true)
    record AccesoEvento(Long id, Long organizadorId) {}
}
