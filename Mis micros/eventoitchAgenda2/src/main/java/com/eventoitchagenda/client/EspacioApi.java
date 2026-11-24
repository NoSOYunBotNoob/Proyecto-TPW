package com.eventoitchagenda.client;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.util.List;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.*;
@FeignClient(name="${microservicios.espacios.nombre:eventoitch-espacios}",url="${microservicios.espacios.url:}")
public interface EspacioApi {
 @GetMapping("/api/espacio/{id}") Respuesta obtener(@PathVariable("id") Long id);
 @GetMapping("/api/espacio") List<Respuesta> listar();
 @JsonIgnoreProperties(ignoreUnknown=true)
 record Respuesta(Long id,String estado,Boolean estatus,String nombre) {}
}

