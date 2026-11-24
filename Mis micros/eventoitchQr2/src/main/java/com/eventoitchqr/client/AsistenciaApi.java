package com.eventoitchqr.client;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;

@FeignClient(name = "${microservicios.asistencia.nombre}", url = "${microservicios.asistencia.url}",
    path = "/api/asistencia")
public interface AsistenciaApi {
    @PostMapping
    Registro registrar(@RequestBody Alta solicitud);

    @GetMapping("/evento/{eventoId}/estudiante/{estudianteId}")
    List<Registro> consultar(@PathVariable("eventoId") Long eventoId,
                            @PathVariable("estudianteId") Long estudianteId);

    record Alta(Long idInscripcion, Long idEvento, Long idEstudiante,
                LocalDate fechaAsistencia, LocalDateTime fechaHoraEntrada,
                String metodoValidacion, boolean asistio,Long sesionId) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    record Registro(Long id, Long idInscripcion, Long idEvento, Long idEstudiante,
                    LocalDate fechaAsistencia, LocalDateTime fechaHoraEntrada,
                    String metodoValidacion, Boolean asistio,Long sesionId,Boolean registradaAhora) {}
}
