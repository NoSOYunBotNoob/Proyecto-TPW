package com.eventoitchqr.client;
import java.time.*;
import java.util.List;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.*;
@FeignClient(name="${microservicios.agenda.nombre:eventoitchAgenda2}",url="${microservicios.agenda.url:}")
public interface AgendaClient{
 @GetMapping("/api/agenda/{id}") Agenda obtener(@PathVariable("id")Long id);
 @JsonIgnoreProperties(ignoreUnknown=true)
 record Agenda(Long id,Long eventoId){}
 @GetMapping("/api/agenda/sesiones") List<Sesion> sesiones(@RequestParam("eventoId")Long eventoId);
 @JsonIgnoreProperties(ignoreUnknown=true)
 record Sesion(Long id,Long agendaId,Long eventoId,Long espacioId,LocalDate fecha,LocalTime horaInicio,LocalTime horaFin,String estadoDisponibilidad){}
}
