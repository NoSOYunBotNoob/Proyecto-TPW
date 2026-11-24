package com.eventoitchagenda.client;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.*;

@FeignClient(name = "${microservicios.eventos.nombre:eventos}", url = "${microservicios.eventos.url:}")
public interface EventoClient {
    @GetMapping("${microservicios.eventos.endpoint:/api/eventos}/{id}")
    Evento obtener(@PathVariable("id") Long id);

    @GetMapping("${microservicios.eventos.endpoint:/api/eventos}")
    java.util.List<Evento> listar();

    /** #Pendiente: contrato propuesto, confirmar con Eventos. */
    @JsonIgnoreProperties(ignoreUnknown = true)
    record Evento(Long id, Long espacioId, Boolean activo,
                  @com.fasterxml.jackson.annotation.JsonAlias("titulo") String nombre) {
        public Evento(Long id, Long espacioId, Boolean activo) { this(id,espacioId,activo,null); }
    }
}

