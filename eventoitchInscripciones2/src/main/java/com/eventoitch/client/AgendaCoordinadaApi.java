package com.eventoitch.client;

import java.util.Map;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.*;
import jakarta.validation.constraints.*;

@FeignClient(name="eventoitchAgenda2", contextId="agendaCoordinada")
public interface AgendaCoordinadaApi {
    @PutMapping("/interno/agenda/evento/{id}/sede")
    Map<String,Object> trasladarSede(@PathVariable("id") Long id,@RequestBody CambioSede dto,
        @RequestHeader("X-Confirmados-Maximos") long confirmados);

    record CambioSede(@NotNull @Positive Long espacioId,@NotBlank @Size(max=500) String motivo) {}

    @PostMapping("/interno/agenda/{id}/prever-ampliacion")
    java.util.List<CambioSesion> preverAmpliacion(@PathVariable("id") Long id, @RequestBody Map<String,Object> dto);

    @PutMapping("/interno/agenda/{id}")
    Map<String,Object> actualizar(@PathVariable("id") Long id, @RequestBody Map<String,Object> dto);

    @DeleteMapping("/interno/agenda/{id}")
    void eliminar(@PathVariable("id") Long id);

    @PutMapping("/interno/agenda/evento/{id}/cancelar")
    void cancelarEvento(@PathVariable("id") Long id);

    @PutMapping("/interno/agenda/{id}/sesiones/{original}")
    Map<String,Object> reprogramar(@PathVariable("id") Long id, @PathVariable("original") String original,
        @RequestBody CambioSesion dto);

    @PutMapping("/interno/agenda/{id}/sesiones/{original}")
    Map<String,Object> reprogramarVerificada(@RequestHeader("X-Sin-Inscripciones") boolean sinInscripciones,
        @PathVariable("id") Long id, @PathVariable("original") String original,
        @RequestBody CambioSesion dto);

    @DeleteMapping("/interno/agenda/{id}/sesiones/{original}")
    void cancelarSesion(@PathVariable("id") Long id, @PathVariable("original") String original);

    record CambioSesion(java.time.LocalDate fecha, java.time.LocalTime horaInicio,
                        java.time.LocalTime horaFin, String estadoDisponibilidad,Long revisionEsperada,String motivo,Long consultaClimaId) {
        public CambioSesion(java.time.LocalDate fecha,java.time.LocalTime horaInicio,
                java.time.LocalTime horaFin,String estadoDisponibilidad) {
            this(fecha,horaInicio,horaFin,estadoDisponibilidad,null,null,null);
        }
    }
}

