package com.eventoitchqr.client;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.*;
@FeignClient(name="${microservicios.eventos.nombre:eventoitch-eventos}",url="${microservicios.eventos.url:}")
public interface EventoApi {
 @GetMapping("/api/evento/{id}") Respuesta obtener(@PathVariable("id") Long id);
 @JsonIgnoreProperties(ignoreUnknown=true)
 record Respuesta(Long id,Long espacioId,Boolean estatus,String estado,Integer cupoMaximo) {}
}

