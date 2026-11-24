package com.eventoitchagenda.client;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.*;
@FeignClient(name="eventoitch-clima",url="${microservicios.clima.url:}")
public interface ClimaClient {
    @PostMapping("/api/clima/evaluaciones")
    Respuesta evaluar(@RequestBody Solicitud solicitud);
    record Solicitud(String clave,Long eventoId,Long sesionId,Long revision,LocalDateTime inicio,
                     LocalDateTime fin,String zonaHoraria,BigDecimal latitud,BigDecimal longitud) {}
    @JsonIgnoreProperties(ignoreUnknown=true)
    record Respuesta(Long id,Long eventoId,Long sesionId,Long revision,LocalDateTime inicio,
                     LocalDateTime fin,String zonaHoraria,Boolean riesgo,String motivo,
                     LocalDateTime evaluadaEn,LocalDateTime validaHasta) {}
}


