package com.eventoitchagenda.client;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.util.List;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;

@FeignClient(name="eventoitch-eventos", path = "/api/evento")
public interface EventoApi {
    @GetMapping("/{id}")
    Respuesta obtener(@PathVariable("id") Long id);

    @GetMapping
    List<Respuesta> listar();

    @PutMapping("/{id}/estado")
    Respuesta actualizarEstado(@PathVariable("id") Long id, @RequestBody CambioEstado cambio);

    record CambioEstado(String estado) {}

    @PutMapping("/{id}/sede")
    Respuesta actualizarSede(@PathVariable("id") Long id,@RequestBody CambioSede cambio);

    record CambioSede(Long espacioId,Long espacioAnteriorId) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Respuesta(Long id, Long espacioId, String titulo, Boolean estatus, String estado,
        Integer cupoMaximo,Boolean esAlAireLibre) {}

    @org.springframework.web.bind.annotation.GetMapping("/{id}")
    AccesoEvento accesoEvento(@org.springframework.web.bind.annotation.PathVariable("id") Long id);
    @com.fasterxml.jackson.annotation.JsonIgnoreProperties(ignoreUnknown = true)
    record AccesoEvento(Long id, Long organizadorId) {}
}
