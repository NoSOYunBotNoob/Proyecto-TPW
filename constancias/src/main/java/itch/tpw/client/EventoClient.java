package itch.tpw.client;

import java.util.List;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;

import itch.tpw.dto.EstadoEventoClienteDto;
import itch.tpw.dto.EventoClienteDto;

// Sin url: Feign le pregunta a Eureka donde esta "eventos" (spring.application.name)
@FeignClient(name="eventoitch-eventos")
public interface EventoClient {
    @GetMapping("/api/evento/{id}")
    EventoClienteDto obtenerEvento(@PathVariable("id") Long id);

    @GetMapping("/api/evento")
    List<EventoClienteDto> listarEventos();

    @PutMapping("/api/evento/{id}/estado")
    EventoClienteDto cambiarEstado(@PathVariable("id") Long id, @RequestBody EstadoEventoClienteDto body);

    @org.springframework.web.bind.annotation.GetMapping("/api/evento/{id}")
    AccesoEvento accesoEvento(@org.springframework.web.bind.annotation.PathVariable("id") Long id);
    @com.fasterxml.jackson.annotation.JsonIgnoreProperties(ignoreUnknown = true)
    record AccesoEvento(Long id, Long organizadorId) {}
}
