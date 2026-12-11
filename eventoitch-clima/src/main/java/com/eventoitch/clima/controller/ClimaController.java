
package com.eventoitch.clima.controller;

import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import com.eventoitch.clima.dto.ConsultaClimaRequest;
import com.eventoitch.clima.model.ConsultaClima;
import com.eventoitch.clima.service.ClimaService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/clima")
public class ClimaController {

    private final ClimaService climaService;

    public ClimaController(ClimaService climaService) {
        this.climaService = climaService;
    }

    @PostMapping("/consultar")
    public ResponseEntity<?> consultar(
            @Valid @RequestBody ConsultaClimaRequest request) {
        climaService.validarSolicitudClima(request.getEventoId());

        try {
            ConsultaClima resultado = climaService.consultarYGuardar(
                    request.getEventoId()
            );

            return ResponseEntity.status(HttpStatus.CREATED).body(resultado);

        } catch (ResponseStatusException e) {
            return ResponseEntity.status(e.getStatusCode())
                    .body(Map.of("error", e.getReason()==null ? "Error al consultar el proveedor meteorologico" : e.getReason()));

        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest()
                    .body(Map.of("error", e.getMessage()));

        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", e.getMessage()));
        }
    }

    @GetMapping("/historial")
    public ResponseEntity<List<ConsultaClima>> historial() {
        return ResponseEntity.ok(climaService.filtrarConsultasClima(climaService.obtenerHistorial()));
    }

    @GetMapping("/evento/{eventoId}")
    public ResponseEntity<List<ConsultaClima>> porEvento(
            @PathVariable Long eventoId) {

        return ResponseEntity.ok(climaService.filtrarConsultasClima(
                climaService.obtenerPorEvento(eventoId)));
    }

    @GetMapping("/alertas")
    public ResponseEntity<List<ConsultaClima>> alertas() {
        return ResponseEntity.ok(climaService.filtrarConsultasClima(climaService.obtenerAlertas()));
    }

    @GetMapping("/{id}")
    public ResponseEntity<?> obtenerPorId(@PathVariable Long id) {

        try {
            return ResponseEntity.ok(climaService.obtenerPorId(id));

        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("error", e.getMessage()));
        }
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<?> eliminar(@PathVariable Long id) {

        try {
            climaService.eliminar(id);

            return ResponseEntity.ok(
                    Map.of("mensaje", "Consulta climática eliminada correctamente"));

        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Map.of("error", e.getMessage()));
        }
    }
}


