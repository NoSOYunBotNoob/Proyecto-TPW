package com.eventoitch.notificaciones.client;
import java.util.List;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
@FeignClient(name = "eventoitchInscripciones2", contextId = "destinatariosNotificaciones")
public interface InscripcionClient {
    @GetMapping("/api/inscripciones")
    List<Participacion> listarParticipacion(@RequestParam("eventoId") Long eventoId,
            @RequestParam("estudianteId") Long estudianteId);
    @com.fasterxml.jackson.annotation.JsonIgnoreProperties(ignoreUnknown = true)
    record Participacion(String estado) {}
}
