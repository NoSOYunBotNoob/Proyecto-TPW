package itch.tpw.client;

import java.util.List;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.*;

import itch.tpw.dto.*;

// Sin url: Feign le pregunta a Eureka donde esta "inscripciones" (spring.application.name)
@FeignClient(name = "eventoitchInscripciones2", url = "${INSCRIPCIONES_URL:http://localhost:9091}")
public interface InscripcionClient {
    @GetMapping("/api/inscripcion/{id}")
    InscripcionClienteDto obtenerInscripcion(@PathVariable("id") Long id);

    @GetMapping("/api/inscripcion/evento/{idEvento}")
    List<InscripcionClienteDto> obtenerPorEvento(@PathVariable("idEvento") Long idEvento);

    @GetMapping("/api/inscripcion/evento/{idEvento}/conteo")
    ConteoInscripcionClienteDto conteo(@PathVariable("idEvento") Long idEvento);
    @GetMapping("/api/inscripciones/buscar")
    Referencia buscar(@RequestParam("eventoId") Long eventoId, @RequestParam("estudianteId") Long estudianteId);

    @GetMapping("/api/inscripciones")
    List<Referencia> listar(@RequestParam("eventoId") Long eventoId, @RequestParam("estudianteId") Long estudianteId);

    @GetMapping("/api/inscripciones/historial/{id}")
    Referencia obtenerReferencia(@PathVariable("id") Long id);

    @com.fasterxml.jackson.annotation.JsonIgnoreProperties(ignoreUnknown = true)
    record Referencia(Long id, Long eventoId, Long estudianteId, Long agendaId) {}
}

