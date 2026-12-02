package itch.tpw.client;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.time.*;
import java.util.List;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.*;
@FeignClient(name="eventoitchAgenda2", url = "${AGENDA_URL:http://localhost:9092}")
public interface AgendaClient {
    @GetMapping("/api/agenda/{agendaId}/sesiones/historial")
    List<Sesion> sesiones(@PathVariable("agendaId") Long agendaId);

    @GetMapping("/api/agenda/sesiones")
    List<Sesion> vigentes(@RequestParam("eventoId") Long eventoId, @RequestParam("fecha") String fechaIso);

    @JsonIgnoreProperties(ignoreUnknown=true)
    record Sesion(Long agendaId,Long eventoId,LocalDate fecha,LocalTime horaInicio,
                  LocalTime horaFin,String estadoDisponibilidad,Long id) {
        public Sesion(Long agendaId,Long eventoId,LocalDate fecha,LocalTime horaInicio,
                      LocalTime horaFin,String estadoDisponibilidad) {
            this(agendaId,eventoId,fecha,horaInicio,horaFin,estadoDisponibilidad,null);
        }
    }
}

