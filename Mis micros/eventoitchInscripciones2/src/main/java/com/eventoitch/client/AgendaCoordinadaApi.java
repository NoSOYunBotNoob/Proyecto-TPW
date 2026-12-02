package com.eventoitch.client;

import java.util.Map;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.*;

@FeignClient(name="${microservicios.agenda.nombre:eventoitchAgenda2}", contextId="agendaCoordinada",
    url="${microservicios.agenda.url:}")
public interface AgendaCoordinadaApi {
    @PostMapping("/interno/agenda/{id}/prever-ampliacion")
    java.util.List<CambioSesion> preverAmpliacion(@RequestHeader("X-Coordinacion") String token,
        @PathVariable("id") Long id, @RequestBody Map<String,Object> dto);

    @PutMapping("/interno/agenda/{id}")
    Map<String,Object> actualizar(@RequestHeader("X-Coordinacion") String token,
        @PathVariable("id") Long id, @RequestBody Map<String,Object> dto);

    @DeleteMapping("/interno/agenda/{id}")
    void eliminar(@RequestHeader("X-Coordinacion") String token, @PathVariable("id") Long id);

    @PutMapping("/interno/agenda/evento/{id}/cancelar")
    void cancelarEvento(@RequestHeader("X-Coordinacion") String token, @PathVariable("id") Long id);

    @PutMapping("/interno/agenda/{id}/sesiones/{original}")
    Map<String,Object> reprogramar(@RequestHeader("X-Coordinacion") String token,
        @PathVariable("id") Long id, @PathVariable("original") String original,
        @RequestBody CambioSesion dto);

    @PutMapping("/interno/agenda/{id}/sesiones/{original}")
    Map<String,Object> reprogramarVerificada(@RequestHeader("X-Coordinacion") String token,
        @RequestHeader("X-Sin-Inscripciones") boolean sinInscripciones,
        @PathVariable("id") Long id, @PathVariable("original") String original,
        @RequestBody CambioSesion dto);

    @DeleteMapping("/interno/agenda/{id}/sesiones/{original}")
    void cancelarSesion(@RequestHeader("X-Coordinacion") String token,
        @PathVariable("id") Long id, @PathVariable("original") String original);

    record CambioSesion(java.time.LocalDate fecha, java.time.LocalTime horaInicio,
                        java.time.LocalTime horaFin, String estadoDisponibilidad,Long revisionEsperada,String motivo,Long consultaClimaId) {
        public CambioSesion(java.time.LocalDate fecha,java.time.LocalTime horaInicio,
                java.time.LocalTime horaFin,String estadoDisponibilidad) {
            this(fecha,horaInicio,horaFin,estadoDisponibilidad,null,null,null);
        }
    }
}

