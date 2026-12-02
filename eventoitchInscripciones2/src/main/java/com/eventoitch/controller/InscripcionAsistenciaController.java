package com.eventoitch.controller;

import com.eventoitch.entity.EstadoInscripcion;
import com.eventoitch.exception.ApiException;
import com.eventoitch.service.InscripcionService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class InscripcionAsistenciaController {
    private final InscripcionService service;
    private final com.eventoitch.repository.InscripcionRepository repository;

    @GetMapping("/api/inscripcion/{id}")
    public InscripcionAsistencia obtener(@PathVariable("id") Long id) {
        var inscripcion = service.obtener(id); com.eventoitch.security.SecurityConfig.propio(inscripcion.getEstudianteId());
        if (Boolean.TRUE.equals(inscripcion.getEliminado())) {
            throw new ApiException(HttpStatus.NOT_FOUND, "Inscripcion inexistente");
        }
        return new InscripcionAsistencia(inscripcion.getId(), inscripcion.getEventoId(),
            inscripcion.getEstudianteId(), inscripcion.getEstado(), inscripcion.getAgendaId());
    }

    @GetMapping("/api/inscripciones/historial/{id}")
    public InscripcionHistorica historica(@PathVariable("id") Long id) {
        if (id==null || id<=0) throw new ApiException(HttpStatus.BAD_REQUEST,"Id invalido");
        var inscripcion=repository.historica(id)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND,"Inscripcion inexistente"));
        com.eventoitch.security.SecurityConfig.propio(inscripcion.getEstudianteId()); return new InscripcionHistorica(inscripcion.getId(),inscripcion.getEventoId(),
            inscripcion.getEstudianteId(),inscripcion.getAgendaId());
    }

    public record InscripcionHistorica(Long id,Long eventoId,Long estudianteId,Long agendaId) {}

    public record InscripcionAsistencia(Long id, Long idEvento, Long idEstudiante, EstadoInscripcion estado, Long agendaId) {}
}


