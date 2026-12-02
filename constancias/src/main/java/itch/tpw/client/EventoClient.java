package itch.tpw.client;

import java.util.List;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.*;

import itch.tpw.dto.*;

// Sin url: Feign le pregunta a Eureka donde esta "eventos" (spring.application.name)
@FeignClient(name = "${EVENTOS_SERVICE:eventoitch-eventos}", url = "${EVENTOS_URL:http://localhost:8083}")
public interface EventoClient {
    @GetMapping("/api/evento/{id}")
    EventoClienteDto obtenerEvento(@PathVariable("id") Long id);

    @GetMapping("/api/evento")
    List<EventoClienteDto> listarEventos();

    @PutMapping("/api/evento/{id}/estado")
    EventoClienteDto cambiarEstado(@PathVariable("id") Long id, @RequestBody EstadoEventoClienteDto body);
}

