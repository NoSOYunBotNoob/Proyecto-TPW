package itch.tpw.client;

import java.util.List;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.*;

import itch.tpw.dto.*;

// Sin url: Feign le pregunta a Eureka donde esta "asistencia" (spring.application.name)
@FeignClient(name = "asistencia", url = "${ASISTENCIA_URL:http://localhost:8088}")
public interface AsistenciaClient {
    @GetMapping("/api/asistencia/evento/{idEvento}/estudiante/{idEstudiante}")
    List<AsistenciaClienteDto> obtenerAsistencias(@PathVariable("idEvento") Long idEvento,
                                                  @PathVariable("idEstudiante") Long idEstudiante);

    @GetMapping("/api/asistencia/evento/{idEvento}/estudiante/{idEstudiante}/resumen")
    ResumenAsistenciaClienteDto resumen(@PathVariable("idEvento") Long idEvento,
                                        @PathVariable("idEstudiante") Long idEstudiante);

    @GetMapping("/api/asistencia/evento/{idEvento}/conteo")
    ConteoAsistenciaClienteDto conteo(@PathVariable("idEvento") Long idEvento);
}

