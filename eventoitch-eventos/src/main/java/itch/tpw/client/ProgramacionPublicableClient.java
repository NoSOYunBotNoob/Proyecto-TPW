package itch.tpw.client;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

@FeignClient(name="eventoitchAgenda2", contextId="programacionPublicable")
public interface ProgramacionPublicableClient {
    @GetMapping("/api/agenda/internal/programacion-publicable")
    List<Agenda> listar(@RequestParam(value="eventoId",required=false) Long eventoId);
    record Agenda(Long id, Long eventoId, Long espacioId, String estado, LocalDateTime inscripcionInicio,
            LocalDateTime inscripcionFin, List<Sesion> sesiones) {}
    record Sesion(Long id, Long espacioId, LocalDate fecha, LocalTime horaInicio, LocalTime horaFin, String estado) {}
}
