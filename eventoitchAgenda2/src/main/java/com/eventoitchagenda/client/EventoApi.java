package com.eventoitchagenda.client;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.util.List;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(name = "${microservicios.eventos.nombre}", url = "${microservicios.eventos.url}", path = "/api/evento")
public interface EventoApi {
    @GetMapping("/{id}")
    Respuesta obtener(@PathVariable("id") Long id);

    @GetMapping
    List<Respuesta> listar();

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Respuesta(Long id, Long espacioId, String titulo, Boolean estatus, String estado) {}
}
