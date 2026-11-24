package com.eventoitch.notificaciones;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.*;
@FeignClient(name="eventoitch-notificaciones",contextId="notificacionesInscripciones",
    url="${microservicios.notificaciones.url:}")
public interface NotificacionesClient {
    @PostMapping("/api/notificaciones/entregas")
    Respuesta entregar(@RequestBody Solicitud solicitud);
    record Solicitud(String clave,Long usuarioId,String titulo,String mensaje,String tipoCodigo,
                     Long eventoId,Long agendaId,Long sesionId,boolean correo) {}
    @JsonIgnoreProperties(ignoreUnknown=true)
    record Respuesta(Long id,String claveIdempotencia) {}
}

