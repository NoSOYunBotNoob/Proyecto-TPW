package com.eventoitchagenda.client;

import com.eventoitchagenda.dto.AgendaDto;
import com.eventoitchagenda.dto.SesionAgendaDto;
import com.eventoitchagenda.dto.SesionAgendaRequestDto;
import java.time.LocalDate;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.*;

@FeignClient(name="${microservicios.inscripciones.nombre:eventoitchInscripciones2}",
    contextId="coordinacionAgenda", url="${microservicios.inscripciones.url:}")
public interface CoordinacionAgendaClient {
    @PutMapping("/api/inscripciones/coordinacion/agendas/{id}")
    AgendaDto actualizar(@PathVariable("id") Long id, @RequestBody AgendaDto dto);

    @DeleteMapping("/api/inscripciones/coordinacion/agendas/{id}")
    void eliminar(@PathVariable("id") Long id);

    @PutMapping("/api/inscripciones/coordinacion/eventos/{eventoId}/cancelar")
    void cancelarEvento(@PathVariable("eventoId") Long eventoId);

    @PutMapping("/api/inscripciones/coordinacion/agendas/{id}/sesiones/{original}")
    SesionAgendaDto reprogramar(@PathVariable("id") Long id,
        @PathVariable("original") String original, @RequestBody SesionAgendaRequestDto dto);

    @DeleteMapping("/api/inscripciones/coordinacion/agendas/{id}/sesiones/{original}")
    void cancelarSesion(@PathVariable("id") Long id, @PathVariable("original") String original);
}

