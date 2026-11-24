package com.eventoitch.client;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.time.*;
import java.util.List;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.*;
@FeignClient(name="${microservicios.agenda.nombre:eventoitchAgenda2}",url="${microservicios.agenda.url:}")
public interface AgendaApi {
 @GetMapping("/api/agenda/{id}") Respuesta obtener(@PathVariable("id") Long id);
 @GetMapping("/api/agenda/{id}/sesiones") List<Sesion> sesiones(@PathVariable("id") Long id);
 @JsonIgnoreProperties(ignoreUnknown=true)
 record Respuesta(Long id,Long eventoId,Long espacioId,Boolean publicada,LocalDateTime inscripcionInicio,
                  LocalDateTime inscripcionFin,String estadoDisponibilidad,Boolean eliminado){}
 @JsonIgnoreProperties(ignoreUnknown=true)
 record Sesion(LocalDate fecha,LocalTime horaInicio,LocalTime horaFin,String estadoDisponibilidad){}
}

