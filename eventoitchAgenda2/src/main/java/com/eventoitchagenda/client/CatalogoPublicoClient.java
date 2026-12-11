package com.eventoitchagenda.client;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.*;

@FeignClient(name="eventoitch-eventos",contextId="catalogoPublico")
public interface CatalogoPublicoClient {
    @GetMapping("/api/publico/eventos/{id}")
    Evento obtener(@PathVariable("id") Long id);
    @JsonIgnoreProperties(ignoreUnknown=true)
    record Evento(Long id, List<Agenda> agendas) {}
    record Agenda(Long id, String estado, LocalDateTime inscripcionInicio, LocalDateTime inscripcionFin,
            boolean admiteInscripcion, List<Sesion> sesiones) {}
    record Sesion(Long id, LocalDate fecha, LocalTime horaInicio, LocalTime horaFin, String estado, Sede sede) {}
    record Sede(Long id, String nombre, String ubicacion) {}
}
