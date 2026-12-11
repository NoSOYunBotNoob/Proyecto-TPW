package com.eventoitch.clima.controller;
import com.eventoitch.clima.dto.EvaluarSesionRequest;
import com.eventoitch.clima.model.EvaluacionSesion;
import com.eventoitch.clima.repository.EvaluacionSesionRepository;
import com.eventoitch.clima.service.EvaluacionSesionService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
@RestController
@RequestMapping("/api/clima/evaluaciones")
public class EvaluacionSesionController {
    private final EvaluacionSesionService service;
    private final EvaluacionSesionRepository repository;
    public EvaluacionSesionController(EvaluacionSesionService service, EvaluacionSesionRepository repository) {
        this.service = service;
        this.repository = repository;
    }
    @PostMapping
    public EvaluacionSesion evaluar(@Valid @RequestBody EvaluarSesionRequest solicitud) {
        service.validarSolicitudEvaluacion(solicitud);
        return service.evaluar(solicitud);
    }
    @GetMapping("/{id}")
    public EvaluacionSesion obtener(@PathVariable("id") Long id) {
        return repository.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,"Evaluacion inexistente"));
    }
}
